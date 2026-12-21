package ru.mirea.project.android.model;

public class DonationRequestDto {
    public String id;
    public String externalCode;
    public String donorId;
    public String donorName;
    public String donorBloodGroup;
    public String donationDate;
    public String status;
    public boolean urgent;
    public int priorityScore;
    public int bloodVolumeGoal;
    public String calculatedPriority;
    public String description;
    public java.util.Set<String> tags;
    public boolean archived;
    public long version;
    public String createdAt;
    public String updatedAt;
}
