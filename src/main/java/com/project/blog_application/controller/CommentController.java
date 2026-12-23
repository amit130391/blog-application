
package com.project.blog_application.controller;

import com.project.blog_application.dto.CommentRequestDto;
import com.project.blog_application.dto.CommentResponseDto;
import com.project.blog_application.dto.PostResponseDto;
import com.project.blog_application.security.CustomUserDetails;
import com.project.blog_application.service.CommentService;
import com.project.blog_application.service.PostService;

import jakarta.validation.Valid;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/posts")
public class CommentController {

    private final CommentService commentService;
    private final PostService postService;

    public CommentController(
            CommentService commentService,
            PostService postService) {

        this.commentService = commentService;
        this.postService = postService;
    }

    // Adds a new comment to a blog post.
    @PostMapping("/{id}/comments")
    public String addComment(
            @PathVariable Long id,
            @Valid @ModelAttribute("commentRequestDto")
            CommentRequestDto dto,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        boolean loggedIn = authentication != null
                && authentication.getPrincipal()
                instanceof CustomUserDetails;

        // Validate name and email only for guests.
        if (!loggedIn) {

            if (dto.getName() == null || dto.getName().isBlank()) {
                bindingResult.rejectValue(
                        "name",
                        "name.required",
                        "Name is required"
                );
            }

            if (dto.getEmail() == null || dto.getEmail().isBlank()) {
                bindingResult.rejectValue(
                        "email",
                        "email.required",
                        "Email is required"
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
                        "loggedInUserId",
                        userDetails.getUser().getId()
                );

                model.addAttribute(
                        "loggedInUserRole",
                        userDetails.getUser().getRole()
                );

                model.addAttribute(
                        "loggedInUserName",
                        userDetails.getUser().getName()
                );

                model.addAttribute(
                        "loggedInUserEmail",
                        userDetails.getUser().getEmail()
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

    // Updates an existing comment.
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

    // Deletes an existing comment.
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
    }
}
