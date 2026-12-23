package com.ryan.personal_website_backend.portfolio.internal;

import com.ryan.personal_website_backend.shared.BadRequestException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ProjectService {
    private final ProjectRepo projectRepo;
    public List<ResponseProjectDTO> getProjects() { return projectRepo.findAllByOrderByDisplayOrderAsc().stream().map(this::response).toList(); }
    public ResponseProjectDTO create(CreateProjectDTO dto) { Project project = new Project(); apply(project, dto); return response(projectRepo.save(project)); }
    public ResponseProjectDTO update(UUID id, CreateProjectDTO dto) { Project project = projectRepo.findById(id).orElseThrow(() -> new IllegalArgumentException("Project not found")); apply(project, dto); return response(projectRepo.save(project)); }
    public void delete(UUID id) { projectRepo.deleteById(id); }
    private void apply(Project project, CreateProjectDTO dto) {
        project.setTitle(dto.title()); project.setDescription(dto.description()); project.setImagePath(dto.imagePath()); project.setProjectUrl(blankToNull(dto.projectUrl())); project.setRepoUrl(blankToNull(dto.repoUrl())); project.setTechnologies(technologies(dto)); project.setDisplayOrder(dto.displayOrder() == null ? 999 : dto.displayOrder());
        if (project.getProjectUrl() == null && project.getRepoUrl() == null) throw new BadRequestException("Add a live link, a code link, or both.");
    }
    private static String[] technologies(CreateProjectDTO dto) { return dto.technologies() == null ? new String[0] : dto.technologies().stream().filter(name -> name != null && !name.isBlank()).map(String::trim).distinct().toArray(String[]::new); }
    private static String blankToNull(String value) { return value == null || value.isBlank() ? null : value.trim(); }
    private ResponseProjectDTO response(Project project) { return new ResponseProjectDTO(project.getId(), project.getTitle(), project.getDescription(), project.getImagePath(), project.getProjectUrl(), project.getRepoUrl(), project.getTechnologies(), project.getDisplayOrder()); }
}
