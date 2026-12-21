package ru.mirea.project.android.model;

import java.util.Set;

public class DonationRequestRequest {
    public String externalCode;
    public String donorId;
    public String donationDate;
    public String status;
    public boolean urgent;
    public int priorityScore;
    public int bloodVolumeGoal;
    public String description;
    public Set<String> tags;
    public Long version;
}
