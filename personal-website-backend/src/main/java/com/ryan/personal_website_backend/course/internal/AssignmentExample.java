package com.ryan.personal_website_backend.course.internal;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * What goes in and what must come out, to make the question clear without saying how to solve it.
 *
 * @param input       null when nothing goes in, for a task that only prints
 * @param explanation null when the output speaks for itself
 */
@Embeddable
record AssignmentExample(
        @Column(columnDefinition = "TEXT") @Size(max = 4000) String input,
        @Column(nullable = false, columnDefinition = "TEXT") @NotBlank @Size(max = 4000) String output,
        @Column(columnDefinition = "TEXT") @Size(max = 2000) String explanation
) {
}
