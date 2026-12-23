package com.project.blog_application.service;

import com.project.blog_application.Exception.PostNotFoundException;
import com.project.blog_application.Exception.UserNotFoundException;
import com.project.blog_application.dto.PostRequestDto;
import com.project.blog_application.dto.PostResponseDto;
import com.project.blog_application.entity.Post;
import com.project.blog_application.entity.Role;
import com.project.blog_application.entity.Tag;
import com.project.blog_application.entity.User;
import com.project.blog_application.repository.PostRepository;
import com.project.blog_application.security.CustomUserDetails;
import jakarta.persistence.criteria.*;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.LocalDateTime;
import java.util.*;

@Service("postService")
public class PostService {

    private final PostRepository postRepository;
    private final UserService userService;
    private final TagService tagService;

    public PostService(PostRepository postRepository, UserService userService, TagService tagService) {
        this.postRepository = postRepository;
        this.userService = userService;
        this.tagService=tagService;
    }

//    @Transactional
//    public Post createPost(Post post, Long authorId){
//        User author = userService.findUserById(authorId);
//        post.setAuthor(author);
//        return postRepository.save(post);
//    }

    @PreAuthorize("hasAnyAuthority('AUTHOR', 'ADMIN')")
    @Transactional
    public PostResponseDto createPost(PostRequestDto dto) {

//        User author = userService.findUserEntityById(dto.getAuthorId());

        User author = getLoggedInUser();

        Post post = convertToEntity(dto);
        post.setAuthor(author);

        if (Boolean.TRUE.equals(dto.getIsPublished())) {
            post.setPublishedAt(LocalDateTime.now());
        } else {
            post.setPublishedAt(null);
        }

        Set<Tag> tags = getTagsFromDto(dto.getTags());
        post.setTags(tags);

        Post savedPost = postRepository.save(post);

        return convertToDto(savedPost);
    }


    public List<PostResponseDto> getAllPosts() {

        List<Post> posts = postRepository.findAll();
        List<PostResponseDto> responseList = new ArrayList<>();

        for (Post post : posts) {
            PostResponseDto dto = convertToDto(post);
            responseList.add(dto);
        }

        return responseList;
    }

    @Transactional(readOnly = true)
    public List<PostResponseDto> getPublishedPosts() {

        List<Post> posts = postRepository.findByIsPublishedTrue();

        List<PostResponseDto> responseList = new ArrayList<>();

        for (Post post : posts) {
            PostResponseDto dto = convertToDto(post);
            responseList.add(dto);
        }

        return responseList;

    }

    @Transactional(readOnly = true)
    public PostResponseDto getPostById(Long id) {

        Optional<Post> optionalPost = postRepository.findById(id);

        if (optionalPost.isEmpty()) {
            throw new PostNotFoundException("Post not found with ID: " + id);
        }

        Post post = optionalPost.get();

        return convertToDto(post);
    }

    @PreAuthorize("hasAnyAuthority('AUTHOR', 'ADMIN')")
    @Transactional
    public PostResponseDto updatePost(Long id, PostRequestDto dto) {

        Optional<Post> optionalPost = postRepository.findById(id);

        if (optionalPost.isEmpty()) {
            throw new PostNotFoundException("Post not found with ID: " + id);
        }

        Post existingPost = optionalPost.get();

        // Check ownership
        User loggedInUser = getLoggedInUser();

        if (!loggedInUser.getRole().equals(Role.ADMIN)
                && !existingPost.getAuthor().getId().equals(loggedInUser.getId())) {
            throw new AccessDeniedException("You cannot edit another author's post");
        }

        existingPost.setTitle(dto.getTitle());
        existingPost.setContent(dto.getContent());

        // Regenerate excerpt
        existingPost.setExcerpt(generateExcerpt(dto.getContent()));

        // Update publishing status
        boolean wasPublished =
                Boolean.TRUE.equals(existingPost.getIsPublished());

        boolean isPublished =
                Boolean.TRUE.equals(dto.getIsPublished());

        if (isPublished && !wasPublished) {
            existingPost.setPublishedAt(LocalDateTime.now());
        }

        if (!isPublished) {
            existingPost.setPublishedAt(null);
        }

        existingPost.setIsPublished(isPublished);

        // Replace existing tags
        Set<Tag> tags = getTagsFromDto(dto.getTags());
        existingPost.setTags(tags);

        Post updatedPost = postRepository.save(existingPost);

        return convertToDto(updatedPost);
    }

    @PreAuthorize("hasAnyAuthority('AUTHOR', 'ADMIN')")
    @Transactional
    public void deletePost(Long id) {

        Optional<Post> optionalPost = postRepository.findById(id);

        if (optionalPost.isEmpty()) {
            throw new PostNotFoundException("Post not found with ID: " + id);
        }

        Post post = optionalPost.get();

        // Check ownership
        User loggedInUser = getLoggedInUser();

        if (!loggedInUser.getRole().equals(Role.ADMIN)
                && !post.getAuthor().getId().equals(loggedInUser.getId())) {
            throw new AccessDeniedException("You cannot delete another author's post");
        }

        postRepository.delete(post);
    }

//    @Transactional(readOnly = true)
//    public Page<PostResponseDto> filterPublishedPosts(
//            Long authorId,
//            List<Long> tagIds,
//            LocalDateTime fromDate,
//            LocalDateTime toDate,
//            String searchTerm,
//            String sortOrder,
//            int page) {
//
//        // Remove unnecessary spaces from the search keyword
//        if (searchTerm != null) {
//            searchTerm = searchTerm.trim();
//
//            if (searchTerm.isEmpty()) {
//                searchTerm = null;
//            }
//        }
//
//        // Handle empty tag list
//        if (tagIds != null && tagIds.isEmpty()) {
//            tagIds = null;
//        }
//
//        // Determine sorting order
//        Sort sort;
//
//        if ("oldest".equalsIgnoreCase(sortOrder)) {
//            sort = Sort.by("publishedAt").ascending();
//        } else {
//            sort = Sort.by("publishedAt").descending();
//        }
//
//        Pageable pageable = PageRequest.of(page, 10, sort);
//
//        Page<Post> postPage = postRepository.filterPublishedPosts(
//                authorId,
//                tagIds,
//                fromDate,
//                toDate,
//                searchTerm,
//                pageable
//        );
//
//        List<PostResponseDto> responseList = new ArrayList<>();
//
//        for (Post post : postPage.getContent()) {
//            PostResponseDto dto = convertToDto(post);
//            responseList.add(dto);
//        }
//
//        return new PageImpl<>(
//                responseList,
//                pageable,
//                postPage.getTotalElements()
//        );
//    }

    public Page<PostResponseDto> filterPublishedPosts(
            Long authorId,
            List<Long> tagIds,
            LocalDateTime fromDate,
            LocalDateTime toDate,
            String searchTerm,
            String sortOrder,
            int page) {

        Specification<Post> specification =
                new Specification<Post>() {

                    @Override
                    public Predicate toPredicate(
                            Root<Post> root,
                            CriteriaQuery<?> query,
                            CriteriaBuilder criteriaBuilder) {

                        List<Predicate> predicates = new ArrayList<>();

                        // Only retrieve published posts
                        predicates.add(
                                criteriaBuilder.isTrue(root.get("isPublished"))
                        );

                        // Filter posts by author
                        if (authorId != null) {
                            predicates.add(
                                    criteriaBuilder.equal(
                                            root.get("author").get("id"),
                                            authorId
                                    )
                            );
                        }

                        // Join Post with Tag
                        Join<Post, Tag> tagJoin =
                                root.join("tags", JoinType.LEFT);

                        // Filter posts by selected tags
                        if (tagIds != null && !tagIds.isEmpty()) {
                            predicates.add(
                                    tagJoin.get("id").in(tagIds)
                            );
                        }

                        // Filter posts published after the selected date
                        if (fromDate != null) {
                            predicates.add(
                                    criteriaBuilder.greaterThanOrEqualTo(
                                            root.<LocalDateTime>get("publishedAt"),
                                            fromDate
                                    )
                            );
                        }

                        // Filter posts published before the selected date
                        if (toDate != null) {
                            predicates.add(
                                    criteriaBuilder.lessThanOrEqualTo(
                                            root.<LocalDateTime>get("publishedAt"),
                                            toDate
                                    )
                            );
                        }

                        // Search in title, content, author name and tag name
                        if (searchTerm != null && !searchTerm.trim().isEmpty()) {

                            String searchPattern =
                                    "%" + searchTerm.trim().toLowerCase() + "%";

                            Predicate titlePredicate =
                                    criteriaBuilder.like(
                                            criteriaBuilder.lower(root.get("title")),
                                            searchPattern
                                    );

                            Predicate contentPredicate =
                                    criteriaBuilder.like(
                                            criteriaBuilder.lower(root.get("content")),
                                            searchPattern
                                    );

                            Predicate authorPredicate =
                                    criteriaBuilder.like(
                                            criteriaBuilder.lower(
                                                    root.get("author").get("name")
                                            ),
                                            searchPattern
                                    );

                            Predicate tagPredicate =
                                    criteriaBuilder.like(
                                            criteriaBuilder.lower(tagJoin.get("name")),
                                            searchPattern
                                    );

                            predicates.add(
                                    criteriaBuilder.or(
                                            titlePredicate,
                                            contentPredicate,
                                            authorPredicate,
                                            tagPredicate
                                    )
                            );
                        }

                        // Avoid duplicate posts caused by joining multiple tags
                        query.distinct(true);

                        // Combine all conditions using AND
                        return criteriaBuilder.and(
                                predicates.toArray(new Predicate[0])
                        );
                    }
                };

        // Create pagination and sorting information
        Sort sort;

        if ("oldest".equalsIgnoreCase(sortOrder)) {
            sort = Sort.by("publishedAt").ascending();
        } else {
            sort = Sort.by("publishedAt").descending();
        }

        Pageable pageable = PageRequest.of(page, 10, sort);

        // Execute the Specification with pagination
        Page<Post> postPage =
                postRepository.findAll(specification, pageable);

        // Convert Post entities into PostResponseDto objects
        List<PostResponseDto> postDtos = new ArrayList<>();

        for (Post post : postPage.getContent()) {
            postDtos.add(convertToDto(post));
        }

        // Return DTO page while preserving pagination information
        return new PageImpl<>(
                postDtos,
                pageable,
                postPage.getTotalElements()
        );
    }

    // DTO TO ENTITY
    private Post convertToEntity(PostRequestDto dto) {

        Post post = new Post();

        post.setTitle(dto.getTitle());
//      post.setExcerpt(dto.getExcerpt());
        post.setContent(dto.getContent());
        post.setExcerpt(generateExcerpt(dto.getContent()));
        post.setPublishedAt(dto.getPublishedAt());
        post.setIsPublished(dto.getIsPublished());

        return post;
    }

    // ENTITY TO DTO
    private PostResponseDto convertToDto(Post post) {

        PostResponseDto dto = new PostResponseDto();

        dto.setId(post.getId());
        dto.setTitle(post.getTitle());
        dto.setExcerpt(post.getExcerpt());
        dto.setContent(post.getContent());

        if (post.getAuthor() != null) {
            dto.setAuthorName(post.getAuthor().getName());
        }

        dto.setPublishedAt(post.getPublishedAt());
        dto.setIsPublished(post.getIsPublished());
        dto.setCreatedAt(post.getCreatedAt());
        dto.setUpdatedAt(post.getUpdatedAt());
        dto.setAuthorId(post.getAuthor().getId());

        // Convert Tag entities into tag names
        List<String> tagNames = new ArrayList<>();

        for (Tag tag : post.getTags()) {
            tagNames.add(tag.getName());
        }

        dto.setTags(tagNames);

        return dto;
    }

    // GET EXISTING TAGS AND CREATE NEW TAGS
    private Set<Tag> getTagsFromDto(String tagInput) {

        Set<Tag> tags = new HashSet<>();

        if(tagInput==null || tagInput.trim().isEmpty()){
            return tags;
        }

        String tagNames[] = tagInput.split(",");

        for(String tagName : tagNames){
            String tname = tagName.trim();
            if(!tname.isEmpty()){
                Tag tag = tagService.createTag(tname);
                tags.add(tag);
            }
        }

        return tags;

    }

    private String generateExcerpt(String content){

        if(content == null || content.trim().isEmpty()){
            return "";
        }

        String normalizedContent = content.replaceAll("\\s+"," ").trim();
        int maxLength = 200;

        if(normalizedContent.length()<=maxLength){
            return normalizedContent;
        }

        int endIndex = normalizedContent.lastIndexOf(' ',maxLength);

        if(endIndex==-1){
            endIndex = maxLength;
        }

        return normalizedContent.substring(0, endIndex) + "....";

    }


    public boolean isPostOwner(Long postId) {
        System.out.println("isPostOwner() method called!");

        Optional<Post> optionalPost = postRepository.findById(postId);

        if (optionalPost.isEmpty()) {
            return false;
        }

        Post post = optionalPost.get();

        User loggedInUser = getLoggedInUser();

        System.out.println("Logged-in user ID: " + loggedInUser.getId());
        System.out.println("Post author ID: " + post.getAuthor().getId());

        return post.getAuthor().getId().equals(loggedInUser.getId());
    }

    private User getLoggedInUser() {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null ||
                !(authentication.getPrincipal() instanceof CustomUserDetails)) {
            throw new AccessDeniedException("User is not authenticated");
        }

        CustomUserDetails userDetails =
                (CustomUserDetails) authentication.getPrincipal();

        return userDetails.getUser();
    }

//    private void checkPostPermission(Post post) {
//
//        User loggedInUser = getLoggedInUser();
//
//        // Admin can modify any post
//        if (loggedInUser.getRole() == Role.ADMIN) {
//            return;
//        }
//
//        // Author can modify only their own posts
//        if (!post.getAuthor().getId().equals(loggedInUser.getId())) {
//            throw new AccessDeniedException(
//                    "You are not authorized to modify this post"
//            );
//        }
//    }

}
