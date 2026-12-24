package com.ryan.personal_website_backend.portfolio.internal;

import com.ryan.personal_website_backend.shared.BadRequestException;
import com.ryan.personal_website_backend.shared.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ProjectService {

    private final ProjectRepo projectRepo;

    public List<ResponseProjectDTO> getProjects() {
        return projectRepo.findAllByOrderByDisplayOrderAsc().stream().map(ResponseProjectDTO::of).toList();
    }

    public ResponseProjectDTO getProject(UUID id) {
        return ResponseProjectDTO.of(project(id));
    }

    public ResponseProjectDTO create(CreateProjectDTO dto) {
        return save(new Project(), dto);
    }

    public ResponseProjectDTO update(UUID id, CreateProjectDTO dto) {
        return save(project(id), dto);
    }

    public void delete(UUID id) {
        projectRepo.deleteById(id);
    }

    private Project project(UUID id) {
        return projectRepo.findById(id).orElseThrow(() -> new NotFoundException("Project not found."));
    }

    private ResponseProjectDTO save(Project project, CreateProjectDTO dto) {
        project.setTitle(dto.title());
        project.setDescription(dto.description());
        project.setImagePath(dto.imagePath());
        project.setProjectUrl(blankToNull(dto.projectUrl()));
        project.setRepoUrl(blankToNull(dto.repoUrl()));
        project.setTechnologies(lines(dto.technologies()));
        project.setDisplayOrder(dto.displayOrder() == null ? 999 : dto.displayOrder());
        project.setRole(blankToNull(dto.role()));
        project.setStartedOn(dto.startedOn());
        project.setFinishedOn(dto.finishedOn());
        project.setPurpose(blankToNull(dto.purpose()));
        project.setHighlights(lines(dto.highlights()));
        project.setFeatures(lines(dto.features()));
        project.setHowBuilt(blankToNull(dto.howBuilt()));
        project.setChallenge(blankToNull(dto.challenge()));
        project.setLearned(blankToNull(dto.learned()));
        project.setScreenshots(lines(dto.screenshots()));
        project.setVideoUrl(blankToNull(dto.videoUrl()));
        if (project.getProjectUrl() == null && project.getRepoUrl() == null) throw new BadRequestException("Add a live link, a code link, or both.");
        if (dto.startedOn() != null && dto.finishedOn() != null && dto.finishedOn().isBefore(dto.startedOn())) throw new BadRequestException("The end date is before the start date.");
        return ResponseProjectDTO.of(projectRepo.save(project));
    }

    private static String[] lines(List<String> values) {
        return values == null ? new String[0] : values.stream().filter(value -> value != null && !value.isBlank()).map(String::trim).distinct().toArray(String[]::new);
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
