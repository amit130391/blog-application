package com.project.blog_application.service;

import com.project.blog_application.entity.Tag;
import com.project.blog_application.repository.TagRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class TagService {

    private final TagRepository tagRepository;

    public TagService(TagRepository tagRepository){
        this.tagRepository=tagRepository;
    }

    public List<Tag> getAllTags(){
        return tagRepository.findAll();
    }

    @Transactional
    public Tag createTag(String name){
        String tagName = name.trim();
        Optional<Tag> existingTag = tagRepository.findByNameIgnoreCase(tagName);
        if(existingTag.isPresent()){
            return existingTag.get();
        }
        Tag tag = new Tag();
        tag.setName(tagName);
        return tagRepository.save(tag);
    }

    @Transactional
    public Tag findTagEntityById(Long id) {

        Optional<Tag> tag = tagRepository.findById(id);

        if (tag.isEmpty()) {
            throw new RuntimeException("Tag not found with ID: " + id);
        }

        return tag.get();
    }


}
