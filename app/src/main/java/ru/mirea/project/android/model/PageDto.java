package ru.mirea.project.android.model;

import java.util.List;

public class PageDto<T> {
    public List<T> content;
    public long totalElements;
    public int totalPages;
    public int number;
    public int size;
}
