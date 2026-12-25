package com.project.blog_application.service;

import com.project.blog_application.Exception.UserNotFoundException;
import com.project.blog_application.dto.UserRequestDto;
import com.project.blog_application.dto.UserResponseDto;
import com.project.blog_application.entity.User;
import com.project.blog_application.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.autoconfigure.WebMvcProperties;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class UserService {

    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {

        this.userRepository = userRepository;
    }

    public UserResponseDto findUserById(Long id) {
        Optional<User> byId = userRepository.findById(id);

        if (byId.isEmpty()) {
            throw new UserNotFoundException(
                    "User with the given Id not found"
            );
        }

        User user = byId.get();

        return convertToDto(user);
    }

    public User findUserEntityById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() ->
                        new UserNotFoundException("User not found with ID: " + id)
                );
    }

    public List<UserResponseDto> getAllUsers() {

        List<User> users = userRepository.findAll();

        List<UserResponseDto> responseList = new ArrayList<>();

        for (User user : users) {
            UserResponseDto dto = convertToDto(user);
            responseList.add(dto);
        }

        return responseList;
    }

    @Transactional
    public UserResponseDto saveUser(UserRequestDto dto) {

        User user = new User();
        user.setName(dto.getName());
        user.setEmail(dto.getEmail());
        user.setPassword(dto.getPassword());

        User savedUser = userRepository.save(user);

        return convertToDto(savedUser);
    }

    private UserResponseDto convertToDto(User user){

        UserResponseDto dto = new UserResponseDto();

        dto.setId(user.getId());
        dto.setName(user.getName());
        dto.setEmail(user.getEmail());

        return dto;
    }

}
