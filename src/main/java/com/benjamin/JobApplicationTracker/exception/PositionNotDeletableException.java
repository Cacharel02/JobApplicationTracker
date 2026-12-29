package com.benjamin.JobApplicationTracker.exception;

public class PositionNotDeletableException extends RuntimeException {

    public PositionNotDeletableException(Long positionId) {
        super("Position id: " + positionId + " cannot be deleted because its application was sent");
    }
}
