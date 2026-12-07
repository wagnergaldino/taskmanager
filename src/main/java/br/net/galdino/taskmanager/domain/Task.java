package br.net.galdino.taskmanager.domain;

import lombok.Getter;
import lombok.Setter;
import org.springframework.util.Assert;
import java.util.Optional;

@Getter
@Setter
public class Task {

    private TaskId id;
    private String title;
    private Optional<String> description;
    private TaskStatus status;

    public Task(String title, Optional<String> description) {
        Assert.notNull(title, "title must not be null");

        this.id = new TaskId();
        this.title = title;
        this.description = description;
        this.status = TaskStatus.PENDING;
    }

    public TaskId getId() {
        return id;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public void setDescription(Optional<String> description) {
        this.description = description;
    }

    public void setStatus(TaskStatus status) {
        this.status = status;
    }

    public void update(Optional<String> title,
                       Optional<String> description,
                       Optional<TaskStatus> status){

        title.ifPresent(this::setTitle);
        description.ifPresent(d -> this.description = Optional.of(d));
        status.ifPresent(this::setStatus);

    }

}
