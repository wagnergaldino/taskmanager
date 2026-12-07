package br.net.galdino.taskmanager.domain;

import br.net.galdino.taskmanager.infrastructure.repository.InMemoryTaskRepository;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
public abstract class TaskRepositoryTest {

    TaskRepository repository;

    protected abstract TaskRepository createRepository();

    @BeforeEach
    void setUp() {
        this.repository = createRepository();
    }

    private Task newTask() {
        return new Task("title", Optional.of("description"));
    }

    @Nested
    @DisplayName("save()")
    class Save {

        @Test
        @DisplayName("stores a task so it can be retrieved by id")
        void storesTask() {
            Task task = newTask();

            repository.save(task);

            assertThat(repository.findById(task.getId())).contains(task);
        }

        @Test
        @DisplayName("overwrites existing task when id is the same")
        void overwritesExistingTask() {
            Task original = newTask();
            Task updated = newTask();
            updated.setTitle("new title");
            updated.setDescription(Optional.of("new description"));
            updated.setId(original.getId());

            repository.save(original);
            repository.save(updated);

            assertThat(repository.findById(original.getId())).contains(updated);
            assertThat(repository.findAll()).hasSize(1);
        }

        @Test
        @DisplayName("makes task visible in findAll()")
        void appearsInFindAll() {
            Task task = newTask();

            repository.save(task);

            assertThat(repository.findAll()).containsExactly(task);
        }
    }

    @Nested
    @DisplayName("findAll()")
    class FindAll {

        @Test
        @DisplayName("returns empty list when repository is empty")
        void emptyRepository() {
            assertThat(repository.findAll()).isEmpty();
        }

        @Test
        @DisplayName("returns all saved tasks")
        void returnsAllTasks() {
            Task t1 = newTask();
            Task t2 = newTask();
            repository.save(t1);
            repository.save(t2);

            assertThat(repository.findAll()).containsExactlyInAnyOrder(t1, t2);
        }

        @Test
        @DisplayName("returns a copy so mutations do not affect the repository")
        void returnsDefensiveCopy() {
            Task task = newTask();
            repository.save(task);

            List<Task> first = repository.findAll();
            first.clear();

            assertThat(repository.findAll()).containsExactly(task);
        }
    }

    @Nested
    @DisplayName("findById()")
    class FindById {

        @Test
        @DisplayName("returns empty optional for unknown id")
        void unknownId() {
            assertThat(repository.findById(new TaskId())).isEmpty();
        }

        @Test
        @DisplayName("returns the task for a known id")
        void knownId() {
            Task task = newTask();
            repository.save(task);

            Optional<Task> result = repository.findById(task.getId());

            assertThat(result).contains(task);
        }
    }

    @Nested
    @DisplayName("delete()")
    class Delete {

        @Test
        @DisplayName("removes task by id")
        void removesTask() {
            Task task = newTask();
            repository.save(task);

            repository.delete(task.getId());

            assertThat(repository.findById(task.getId())).isEmpty();
            assertThat(repository.findAll()).isEmpty();
        }

        @Test
        @DisplayName("is a no-op for unknown id")
        void deletingUnknownIdDoesNothing() {
            Task task = newTask();
            repository.save(task);

            repository.delete(new TaskId());

            assertThat(repository.findAll()).containsExactly(task);
        }
    }

}