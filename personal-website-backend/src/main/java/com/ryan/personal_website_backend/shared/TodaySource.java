package com.ryan.personal_website_backend.shared;

import java.util.List;

/** A module's contribution to the admin's "Today" screen. */
public interface TodaySource {

    /** How many items one module lists at most, so the screen stays quick after a long holiday. */
    int LIMIT = 50;

    List<TodayItem> today();
}
