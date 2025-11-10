package todo;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.concurrent.atomic.AtomicLong;

public class Task implements Serializable {
    private static final long serialVersionUID = 1L;
    private static final AtomicLong ID_GEN = new AtomicLong(1);

    public enum Priority { LOW, MEDIUM, HIGH }

    private long id;
    private String title;
    private String description;
    private Priority priority;
    private LocalDate dueDate;
    private boolean completed;

    public Task() {
        this.id = ID_GEN.getAndIncrement();
        this.title = "";
        this.description = "";
        this.priority = Priority.MEDIUM;
        this.dueDate = null;
        this.completed = false;
    }

    public Task(String title, String description, Priority priority, LocalDate dueDate) {
        this.id = ID_GEN.getAndIncrement();
        this.title = title;
        this.description = description;
        this.priority = priority == null ? Priority.MEDIUM : priority;
        this.dueDate = dueDate;
        this.completed = false;
    }

    // getters & setters
    public long getId() { return id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public Priority getPriority() { return priority; }
    public void setPriority(Priority priority) { this.priority = priority; }
    public LocalDate getDueDate() { return dueDate; }
    public void setDueDate(LocalDate dueDate) { this.dueDate = dueDate; }
    public boolean isCompleted() { return completed; }
    public void setCompleted(boolean completed) { this.completed = completed; }

    @Override
    public String toString() {
        String status = completed ? "[Done]" : "[ ]";
        String p = priority == null ? "MEDIUM" : priority.name();
        String dd = (dueDate == null) ? "" : " (due: " + dueDate.toString() + ")";
        return status + " " + title + " {" + p + "}" + dd;
    }
}

