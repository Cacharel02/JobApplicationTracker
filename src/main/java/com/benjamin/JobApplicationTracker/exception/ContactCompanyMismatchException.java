package com.benjamin.JobApplicationTracker.exception;

public class ContactCompanyMismatchException extends RuntimeException {

    public ContactCompanyMismatchException(Long id) {
        super("Contact with id " + id + " does not belong to the application's company");
    }
}
