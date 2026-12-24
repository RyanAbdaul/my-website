package com.ryan.personal_website_backend.portfolio.internal;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping
@RequiredArgsConstructor
public class ProjectController {
    private final ProjectService projectService;
    @GetMapping("/projects") public List<ResponseProjectDTO> getProjects() { return projectService.getProjects(); }
    @GetMapping("/projects/{id}") public ResponseProjectDTO getProject(@PathVariable UUID id) { return projectService.getProject(id); }
    @PostMapping("/admin/projects") @ResponseStatus(HttpStatus.CREATED) public ResponseProjectDTO create(@Valid @RequestBody CreateProjectDTO dto) { return projectService.create(dto); }
    @PutMapping("/admin/projects/{id}") public ResponseProjectDTO update(@PathVariable UUID id, @Valid @RequestBody CreateProjectDTO dto) { return projectService.update(id, dto); }
    @DeleteMapping("/admin/projects/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void delete(@PathVariable UUID id) { projectService.delete(id); }
}
