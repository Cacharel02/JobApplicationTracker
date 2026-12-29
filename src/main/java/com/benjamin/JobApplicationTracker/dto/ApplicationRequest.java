package com.benjamin.JobApplicationTracker.dto;

import lombok.Data;

import java.util.List;

@Data
public class ApplicationRequest {

    private String applicationChannel;
    private List<Long> contactIds;
}
