package com.ryan.personal_website_backend.article.internal;

import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@AllArgsConstructor
@RequestMapping
public class TagController {

    private final TagService tagService;

    @GetMapping("/tags")
    public List<ResponseTagDTO> getAllTags() {
        return tagService.getAllTags();
    }

    @GetMapping("/tags/{id}")
    public ResponseTagDTO getTagById(@PathVariable UUID id) {
        return tagService.getTagById(id);
    }

    @PostMapping("/admin/tags")
    @ResponseStatus(HttpStatus.CREATED)
    public ResponseTagDTO createTag(@Valid @RequestBody CreateTagDTO dto) {
        return tagService.createTag(dto);
    }

    @DeleteMapping("/admin/tags/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteTag(@PathVariable UUID id) {
        tagService.deleteTag(id);
    }
}
