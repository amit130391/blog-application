package com.project.blog_application.controller;

import com.project.blog_application.dto.*;
import com.project.blog_application.security.CustomUserDetails;
import com.project.blog_application.service.CommentService;
import com.project.blog_application.service.PostService;
import com.project.blog_application.service.TagService;
import com.project.blog_application.service.UserService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@Controller
@RequestMapping("/posts")
public class PostController {

    private final PostService postService;
    private final UserService userService;
    private final CommentService commentService;
    private final TagService tagService;

    public PostController(PostService postService,
                          UserService userService,
                          CommentService commentService,
                          TagService tagService) {
        this.postService = postService;
        this.userService = userService;
        this.commentService = commentService;
        this.tagService = tagService;
    }

    // Retrieves published posts with filtering, searching, sorting, and pagination.
    @GetMapping
    public String getAllPosts(
            @RequestParam(required = false) Long authorId,
            @RequestParam(required = false) List<Long> tagIds,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
            @RequestParam(required = false) String searchTerm,
            @RequestParam(defaultValue = "newest") String sortOrder,
            @RequestParam(defaultValue = "0") int page,
            Model model) {

        LocalDateTime startDate = null;
        LocalDateTime endDate = null;

        if (fromDate != null) {
            startDate = fromDate.atStartOfDay();
        }

        if (toDate != null) {
            endDate = toDate.atTime(LocalTime.MAX);
        }

        Page<PostResponseDto> postPage = postService.filterPublishedPosts(
                authorId,
                tagIds,
                startDate,
                endDate,
                searchTerm,
                sortOrder,
                page
        );

        model.addAttribute("posts", postPage.getContent());

        // Send pagination information
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", postPage.getTotalPages());
        model.addAttribute("totalItems", postPage.getTotalElements());

        // Populate filter dropdowns
        model.addAttribute("users", userService.getAllUsers());
        model.addAttribute("tags", tagService.getAllTags());

        // Preserve selected filter values
        model.addAttribute("selectedAuthorId", authorId);
        model.addAttribute("selectedTagIds", tagIds);
        model.addAttribute("fromDate", fromDate);
        model.addAttribute("toDate", toDate);
        model.addAttribute("searchTerm", searchTerm);
        model.addAttribute("selectedSortOrder", sortOrder);


        return "posts/list";
    }

    // Retrieves a post along with its comments and displays its details.
    @GetMapping("/{id}")
    public String getPostById(@PathVariable Long id, Model model) {

        PostResponseDto post = postService.getPostById(id);

        List<CommentResponseDto> comments =
                commentService.getCommentsByPostId(id);

        model.addAttribute("post", post);
        model.addAttribute("comments", comments);
        model.addAttribute("commentRequestDto", new CommentRequestDto());

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication != null &&
                authentication.getPrincipal() instanceof CustomUserDetails) {

            CustomUserDetails userDetails =
                    (CustomUserDetails) authentication.getPrincipal();

            model.addAttribute("loggedInUserId",
                    userDetails.getUser().getId());

            model.addAttribute("loggedInUserRole",
                    userDetails.getUser().getRole());

            model.addAttribute("loggedInUserName",
                    userDetails.getUser().getName());

            model.addAttribute("loggedInUserEmail",
                    userDetails.getUser().getEmail());
        }

        return "posts/details";
    }

    // Displays the form for creating a new blog post.
    @GetMapping("/new")
    public String showCreatePostForm(Model model) {

        PostRequestDto postRequestDto = new PostRequestDto();

        List<UserResponseDto> users = userService.getAllUsers();

        model.addAttribute("postRequestDto", postRequestDto);
        model.addAttribute("users", users);

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        CustomUserDetails userDetails =
                (CustomUserDetails) authentication.getPrincipal();

        model.addAttribute("authorName",
                userDetails.getUser().getName());

        return "posts/create";
    }


    /*@PostMapping
    public String createPost(
            @ModelAttribute("postRequestDto") PostRequestDto dto,
            RedirectAttributes redirectAttributes) {

        postService.createPost(dto);

        redirectAttributes.addFlashAttribute(
                "successMessage",
                "Your blog post has been created successfully!"
        );

        return "redirect:/posts";
    }*/

    // Creates a new blog post and redirects to the posts listing page.
    @PostMapping
    public String createPost(
            @Valid @ModelAttribute("postRequestDto") PostRequestDto dto,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {

            Authentication authentication =
                    SecurityContextHolder.getContext().getAuthentication();

            CustomUserDetails userDetails =
                    (CustomUserDetails) authentication.getPrincipal();

            model.addAttribute("users", userService.getAllUsers());

            model.addAttribute(
                    "authorName",
                    userDetails.getUser().getName()
            );

            return "posts/create";
        }

        postService.createPost(dto);

        redirectAttributes.addFlashAttribute(
                "successMessage",
                "Your blog post has been created successfully!"
        );

        return "redirect:/posts";
    }

    // Retrieves an existing post and populates the form for editing.
    @GetMapping("/{id}/edit")
    public String showUpdatePostForm(
            @PathVariable Long id,
            Model model) {

        PostResponseDto post = postService.getPostById(id);

        PostRequestDto dto = new PostRequestDto();

        dto.setTitle(post.getTitle());
        dto.setContent(post.getContent());
        dto.setIsPublished(post.getIsPublished());

        StringBuilder tagNames = new StringBuilder();

        for (int i = 0; i < post.getTags().size(); i++) {
            if (i > 0) {
                tagNames.append(", ");
            }

            tagNames.append(post.getTags().get(i));
        }

        dto.setTags(tagNames.toString());

        model.addAttribute("postRequestDto", dto);
        model.addAttribute("postId", id);

        return "posts/edit";
    }

    // Updates an existing blog post and redirects to its details page.
    /*@PostMapping("/{id}")
    public String updatePost(
            @PathVariable Long id,
            @ModelAttribute("postRequestDto") PostRequestDto dto,
            RedirectAttributes redirectAttributes) {

        postService.updatePost(id, dto);

        redirectAttributes.addFlashAttribute(
                "successMessage",
                "Post updated successfully!"
        );

        return "redirect:/posts/" + id;
    }*/

    @PostMapping("/{id}")
    public String updatePost(
            @PathVariable Long id,
            @Valid @ModelAttribute("postRequestDto") PostRequestDto dto,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {

            model.addAttribute("postId", id);

            return "posts/edit";
        }

        postService.updatePost(id, dto);

        redirectAttributes.addFlashAttribute(
                "successMessage",
                "Post updated successfully!"
        );

        return "redirect:/posts/" + id;
    }

    // Deletes a blog post and redirects to the posts listing page.
    @PostMapping("/{id}/delete")
    public String deletePost(
            @PathVariable Long id,
            RedirectAttributes redirectAttributes) {

        postService.deletePost(id);

        redirectAttributes.addFlashAttribute(
                "successMessage",
                "Post deleted successfully!"
        );

        return "redirect:/posts";
    }

    // Adds a new comment to the specified blog post.
   /* @PostMapping("/{id}/comments")
    public String addComment(
            @PathVariable Long id,
            @ModelAttribute("commentRequestDto") CommentRequestDto dto,
            RedirectAttributes redirectAttributes) {

        commentService.addComment(id, dto);

        redirectAttributes.addFlashAttribute(
                "successMessage",
                "Your comment has been added successfully!"
        );

        return "redirect:/posts/" + id;
    }*/

    /*@PostMapping("/{id}/comments")
    public String addComment(
            @PathVariable Long id,
            @Valid @ModelAttribute("commentRequestDto") CommentRequestDto dto,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        boolean loggedIn = authentication != null
                && authentication.getPrincipal() instanceof CustomUserDetails;

        // Validate name and email only for guests
        if (!loggedIn) {
            if (dto.getName() == null || dto.getName().isBlank()) {
                bindingResult.rejectValue(
                        "name", "name.required", "Name is required"
                );
            }

            if (dto.getEmail() == null || dto.getEmail().isBlank()) {
                bindingResult.rejectValue(
                        "email", "email.required", "Email is required"
                );
            }
        }

        if (bindingResult.hasErrors()) {

            PostResponseDto post = postService.getPostById(id);
            List<CommentResponseDto> comments =
                    commentService.getCommentsByPostId(id);

            model.addAttribute("post", post);
            model.addAttribute("comments", comments);

            if (loggedIn) {
                CustomUserDetails userDetails =
                        (CustomUserDetails) authentication.getPrincipal();

                model.addAttribute(
                        "loggedInUserId", userDetails.getUser().getId()
                );
                model.addAttribute(
                        "loggedInUserRole", userDetails.getUser().getRole()
                );
                model.addAttribute(
                        "loggedInUserName", userDetails.getUser().getName()
                );
                model.addAttribute(
                        "loggedInUserEmail", userDetails.getUser().getEmail()
                );
            }

            return "posts/details";
        }

        commentService.addComment(id, dto);

        redirectAttributes.addFlashAttribute(
                "successMessage",
                "Your comment has been added successfully!"
        );

        return "redirect:/posts/" + id;
    }

    // Updates an existing comment on a blog post.
    @PostMapping("/{postId}/comments/{commentId}")
    public String updateComment(
            @PathVariable Long postId,
            @PathVariable Long commentId,
            @ModelAttribute CommentRequestDto dto,
            RedirectAttributes redirectAttributes) {

        commentService.updateComment(postId, commentId, dto);

        redirectAttributes.addFlashAttribute(
                "successMessage",
                "Comment updated successfully!"
        );

        return "redirect:/posts/" + postId;
    }

    // Deletes a comment from the specified blog post.
    @PostMapping("/{postId}/comments/{commentId}/delete")
    public String deleteComment(
            @PathVariable Long postId,
            @PathVariable Long commentId,
            RedirectAttributes redirectAttributes) {

        commentService.deleteComment(postId, commentId);

        redirectAttributes.addFlashAttribute(
                "successMessage",
                "Comment deleted successfully!"
        );

        return "redirect:/posts/" + postId;
    }*/

}
