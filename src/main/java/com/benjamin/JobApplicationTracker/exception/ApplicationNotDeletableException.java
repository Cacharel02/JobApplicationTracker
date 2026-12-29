package com.benjamin.JobApplicationTracker.exception;

import com.benjamin.JobApplicationTracker.entity.ApplicationState;

public class ApplicationNotDeletableException extends RuntimeException {

    public ApplicationNotDeletableException(Long applicationId, ApplicationState state) {
        super("Application id: " + applicationId + " cannot be deleted in state: " + state);
    }
}
