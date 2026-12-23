package com.project.blog_application.service;

import com.project.blog_application.Exception.PostNotFoundException;
import com.project.blog_application.dto.CommentRequestDto;
import com.project.blog_application.dto.CommentResponseDto;
import com.project.blog_application.entity.Comment;
import com.project.blog_application.entity.Post;
import com.project.blog_application.entity.Role;
import com.project.blog_application.entity.User;
import com.project.blog_application.repository.CommentRepository;
import com.project.blog_application.repository.PostRepository;
import com.project.blog_application.security.CustomUserDetails;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import org.springframework.security.access.AccessDeniedException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class CommentService {

    private final CommentRepository commentRepository;
    private final PostRepository postRepository;

    public CommentService(
            CommentRepository commentRepository,
            PostRepository postRepository) {

        this.commentRepository = commentRepository;
        this.postRepository = postRepository;
    }

    /*@Transactional
    public CommentResponseDto addComment(
            Long postId,
            CommentRequestDto dto) {

        Optional<Post> optionalPost = postRepository.findById(postId);

        if (optionalPost.isEmpty()) {
            throw new PostNotFoundException(
                    "Post not found with ID: " + postId);
        }

        Post post = optionalPost.get();

        Comment comment = convertToEntity(dto);

        comment.setPost(post);

        Comment savedComment = commentRepository.save(comment);

        return convertToDto(savedComment);
    }*/

    @Transactional
    public CommentResponseDto addComment(
            Long postId,
            CommentRequestDto dto) {

        Optional<Post> optionalPost = postRepository.findById(postId);

        if (optionalPost.isEmpty()) {
            throw new PostNotFoundException(
                    "Post not found with ID: " + postId);
        }

        Post post = optionalPost.get();

        Comment comment = convertToEntity(dto);

        comment.setPost(post);

        // Check whether the user is authenticated
        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication != null &&
                authentication.getPrincipal() instanceof CustomUserDetails) {

            // Logged-in user
            CustomUserDetails userDetails =
                    (CustomUserDetails) authentication.getPrincipal();

            User loggedInUser = userDetails.getUser();

            // Get name and email from the authenticated user
            comment.setName(loggedInUser.getName());
            comment.setEmail(loggedInUser.getEmail());

            // Associate comment with the registered user
            comment.setUser(loggedInUser);
        }

        // For guests, name and email remain from the DTO.
        // user remains null.

        Comment savedComment = commentRepository.save(comment);

        return convertToDto(savedComment);
    }

    // GET COMMENTS BY POST ID
    @Transactional(readOnly = true)
    public List<CommentResponseDto> getCommentsByPostId(Long postId) {

        List<Comment> comments = commentRepository.findByPostId(postId);

        List<CommentResponseDto> responseList = new ArrayList<>();

        for (Comment comment : comments) {
            CommentResponseDto dto = convertToDto(comment);
            responseList.add(dto);
        }

        return responseList;
    }

   /* @Transactional
    public CommentResponseDto updateComment(
            Long postId, Long commentId, CommentRequestDto dto) {

        Comment comment = findCommentForPost(postId, commentId);

        comment.setName(dto.getName());
        comment.setEmail(dto.getEmail());
        comment.setComment(dto.getComment());

        Comment updatedComment = commentRepository.save(comment);

        return convertToDto(updatedComment);
    }*/

    @Transactional
    public CommentResponseDto updateComment(
            Long postId, Long commentId, CommentRequestDto dto) {

        Comment comment = findCommentForPost(postId, commentId);

        // Check whether the logged-in user owns this comment
        checkCommentOwnership(comment);

        // Update only the comment text
        comment.setComment(dto.getComment());

        Comment updatedComment = commentRepository.save(comment);

        return convertToDto(updatedComment);
    }

   /* @Transactional
    public void deleteComment(Long postId, Long commentId) {

        Comment comment = findCommentForPost(postId, commentId);

        commentRepository.delete(comment);
    }*/

    @Transactional
    public void deleteComment(Long postId, Long commentId) {

        Comment comment = findCommentForPost(postId, commentId);

        // Check whether the logged-in user owns this comment
        checkCommentOwnership(comment);

        commentRepository.delete(comment);
    }

    private Comment findCommentForPost(Long postId, Long commentId) {

        Optional<Comment> optionalComment =
                commentRepository.findByIdAndPostId(commentId, postId);

        if (optionalComment.isEmpty()) {
            throw new RuntimeException(
                    "Comment not found for the specified post."
            );
        }

        return optionalComment.get();
    }

    private void checkCommentOwnership(Comment comment) {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        // Check whether a user is logged in
        if (authentication == null ||
                !(authentication.getPrincipal() instanceof CustomUserDetails)) {

            throw new AccessDeniedException(
                    "You must be logged in to modify comments."
            );
        }

        CustomUserDetails userDetails =
                (CustomUserDetails) authentication.getPrincipal();

        User loggedInUser = userDetails.getUser();

        // ADMIN can modify any comment
        if (loggedInUser.getRole().equals(Role.ADMIN)) {
            return;
        }

        // Guest comments cannot be modified by authors
        if (comment.getUser() == null) {

            throw new AccessDeniedException(
                    "You cannot modify this comment."
            );
        }

        // AUTHOR can modify only their own comments
        if (!comment.getUser().getId().equals(loggedInUser.getId())) {

            throw new AccessDeniedException(
                    "You can only modify your own comments."
            );
        }
    }

    // DTO TO ENTITY
    private Comment convertToEntity(CommentRequestDto dto) {

        Comment comment = new Comment();

        comment.setName(dto.getName());
        comment.setEmail(dto.getEmail());
        comment.setComment(dto.getComment());

        return comment;
    }

    // ENTITY TO DTO
    private CommentResponseDto convertToDto(Comment comment) {

        CommentResponseDto dto = new CommentResponseDto();

        dto.setId(comment.getId());
        dto.setName(comment.getName());
        dto.setEmail(comment.getEmail());
        dto.setComment(comment.getComment());
        dto.setCreatedAt(comment.getCreatedAt());

        if (comment.getUser() != null) {
            dto.setUserId(comment.getUser().getId());
        }

        return dto;
    }

}
