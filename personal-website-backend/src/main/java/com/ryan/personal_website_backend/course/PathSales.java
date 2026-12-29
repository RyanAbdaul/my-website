package com.ryan.personal_website_backend.course;

import java.util.UUID;

/** Selling a path or a package: several courses with one payment. */
public interface PathSales {

    /** Refuses with a reason the student can read when the path isn't for sale, or gives them nothing new. */
    PathOffer requireForSale(UUID studentId, UUID pathId);

    /** Opens every course of the path that is ready. The others open by themselves on the day they are. Idempotent. */
    void give(UUID studentId, UUID pathId);

    /** Takes back what came with the path. Courses the student got in another way stay. Idempotent. */
    void takeBack(UUID studentId, UUID pathId);

    /** Opens this course again if a path of the student has it, after its own payment was returned. */
    void giveAgain(UUID studentId, UUID courseId);
}
