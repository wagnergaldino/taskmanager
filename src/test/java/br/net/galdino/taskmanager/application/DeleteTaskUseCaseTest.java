package br.net.galdino.taskmanager.application;

import br.net.galdino.taskmanager.domain.Task;
import br.net.galdino.taskmanager.domain.TaskId;
import br.net.galdino.taskmanager.domain.TaskNotFoundException;
import br.net.galdino.taskmanager.domain.TaskRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@SpringBootTest
@ExtendWith(MockitoExtension.class)
class DeleteTaskUseCaseTest {

    @Mock
    private TaskRepository repository;

    private DeleteTaskUseCase useCase;

    @BeforeEach
    void setUp() {
        useCase = new DeleteTaskUseCase(repository);
    }

    private Task existingTask() {
        return new Task("existing", Optional.empty());
    }

    @Nested
    @DisplayName("execute() — task exists")
    class TaskExists {

        @Test
        @DisplayName("deletes the task from the repository")
        void deletesTask() {
            TaskId id = new TaskId();
            when(repository.findById(id)).thenReturn(Optional.of(existingTask()));

            useCase.execute(id);

            verify(repository).delete(id);
        }

        @Test
        @DisplayName("looks up the task before deleting it")
        void looksUpBeforeDeleting() {
            TaskId id = new TaskId();
            when(repository.findById(id)).thenReturn(Optional.of(existingTask()));

            useCase.execute(id);

            var inOrder = inOrder(repository);
            inOrder.verify(repository).findById(id);
            inOrder.verify(repository).delete(id);
        }

        @Test
        @DisplayName("does not throw when the task exists")
        void doesNotThrow() {
            TaskId id = new TaskId();
            when(repository.findById(id)).thenReturn(Optional.of(existingTask()));

            assertThatCode(() -> useCase.execute(id)).doesNotThrowAnyException();
        }

        @Test
        @DisplayName("calls the repository exactly once each for findById and delete")
        void callsRepositoryExactlyOnceEach() {
            TaskId id = new TaskId();
            when(repository.findById(id)).thenReturn(Optional.of(existingTask()));

            useCase.execute(id);

            verify(repository, times(1)).findById(id);
            verify(repository, times(1)).delete(id);
            verifyNoMoreInteractions(repository);
        }

        @Test
        @DisplayName("uses the exact id that was passed in (no re-wrapping)")
        void usesExactId() {
            TaskId id = new TaskId(UUID.fromString("00000000-0000-0000-0000-000000000001"));
            when(repository.findById(id)).thenReturn(Optional.of(existingTask()));

            useCase.execute(id);

            verify(repository).findById(id);
            verify(repository).delete(id);
            verifyNoMoreInteractions(repository);
        }
    }

    @Nested
    @DisplayName("execute() — task does not exist")
    class TaskDoesNotExist {

        @Test
        @DisplayName("throws TaskNotFoundException when the task is unknown")
        void throwsWhenTaskNotFound() {
            TaskId id = new TaskId();
            when(repository.findById(id)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> useCase.execute(id))
                    .isInstanceOf(TaskNotFoundException.class);
        }

        @Test
        @DisplayName("exception message contains the not-found task id")
        void exceptionMessageContainsId() {
            TaskId id = new TaskId(UUID.fromString("00000000-0000-0000-0000-000000000042"));
            when(repository.findById(id)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> useCase.execute(id))
                    .isInstanceOf(TaskNotFoundException.class)
                    .hasMessage("Task with id " + id + " not found");
        }

        @Test
        @DisplayName("never calls delete() when the task is missing")
        void neverDeletesWhenMissing() {
            TaskId id = new TaskId();
            when(repository.findById(id)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> useCase.execute(id))
                    .isInstanceOf(TaskNotFoundException.class);

            verify(repository).findById(id);
            verify(repository, never()).delete(any());
        }

        @Test
        @DisplayName("does not swallow any other repository exceptions from findById")
        void propagatesFindByIdFailure() {
            TaskId id = new TaskId();
            when(repository.findById(id)).thenThrow(new IllegalStateException("boom"));

            assertThatThrownBy(() -> useCase.execute(id))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("boom");

            verify(repository, never()).delete(any());
        }
    }

    @Nested
    @DisplayName("execute() — edge cases")
    class EdgeCases {

        @Test
        @DisplayName("null id is passed to findById; TaskNotFoundException is thrown with null in the message")
        void nullIdIsPassedThrough() {
            when(repository.findById(null)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> useCase.execute(null))
                    .isInstanceOf(TaskNotFoundException.class)
                    .hasMessage("Task with id null not found");

            verify(repository).findById(null);
            verify(repository, never()).delete(any());
        }
    }
}