package com.benjamin.JobApplicationTracker.entity;

public enum ApplicationState {
    TO_SEND,
    SENT;

    public boolean canTransitionTo(ApplicationState targetState) {
        return this == TO_SEND && targetState == SENT;
    }
}
