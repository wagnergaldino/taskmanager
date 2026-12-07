package br.net.galdino.taskmanager.application;

import br.net.galdino.taskmanager.application.input.CreateTaskInput;
import br.net.galdino.taskmanager.application.output.TaskOutput;
import br.net.galdino.taskmanager.domain.Task;
import br.net.galdino.taskmanager.domain.TaskRepository;
import br.net.galdino.taskmanager.domain.TaskStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@SpringBootTest
@ExtendWith(MockitoExtension.class)
class CreateTaskUseCaseTest {

    @Mock
    private TaskRepository repository;

    private CreateTaskUseCase useCase;

    @BeforeEach
    void setUp() {
        useCase = new CreateTaskUseCase(repository);
    }

    private CreateTaskInput input() {
        return new CreateTaskInput("Write tests", Optional.of("Cover CreateTaskUseCase"));
    }

    @Nested
    @DisplayName("execute() — happy path")
    class ExecuteHappyPath {

        @Test
        @DisplayName("returns a TaskOutput with the input title and description")
        void returnsOutputPopulatedFromInput() {
            when(repository.save(any(Task.class)))
                    .thenAnswer(inv -> inv.getArgument(0));

            TaskOutput output = useCase.execute(input());

            assertThat(output.title()).isEqualTo("Write tests");
            assertThat(output.description()).contains("Cover CreateTaskUseCase");
        }

        @Test
        @DisplayName("returns a TaskOutput with a non-null, non-blank id")
        void returnsOutputWithId() {
            when(repository.save(any(Task.class)))
                    .thenAnswer(inv -> inv.getArgument(0));

            TaskOutput output = useCase.execute(input());

            assertThat(output.id()).isNotBlank();
            assertThat(UUID.fromString(output.id()))
                    .as("output id should be a valid UUID string")
                    .isNotNull();
        }

        @Test
        @DisplayName("returns PENDING status for a freshly created task")
        void returnsPendingStatus() {
            when(repository.save(any(Task.class)))
                    .thenAnswer(inv -> inv.getArgument(0));

            TaskOutput output = useCase.execute(input());

            assertThat(output.status()).isEqualTo(TaskStatus.PENDING.name());
        }

        @Test
        @DisplayName("propagates an empty Optional description unchanged")
        void handlesEmptyDescription() {
            when(repository.save(any(Task.class)))
                    .thenAnswer(inv -> inv.getArgument(0));

            TaskOutput output = useCase.execute(
                    new CreateTaskInput("No description", Optional.empty()));

            assertThat(output.description()).isEmpty();
        }

        @Test
        @DisplayName("persists exactly one task")
        void persistsOneTask() {
            when(repository.save(any(Task.class)))
                    .thenAnswer(inv -> inv.getArgument(0));

            useCase.execute(input());

            verify(repository, times(1)).save(any(Task.class));
        }
    }

    @Nested
    @DisplayName("execute() — interaction with the repository")
    class RepositoryInteraction {

        @Test
        @DisplayName("saves a Task built from the input")
        void savesTaskBuiltFromInput() {
            when(repository.save(any(Task.class)))
                    .thenAnswer(inv -> inv.getArgument(0));

            useCase.execute(new CreateTaskInput("my title", Optional.of("my description")));

            ArgumentCaptor<Task> captor = ArgumentCaptor.forClass(Task.class);
            verify(repository).save(captor.capture());

            Task saved = captor.getValue();
            assertThat(saved.getTitle()).isEqualTo("my title");
            assertThat(saved.getDescription()).contains("my description");
            assertThat(saved.getStatus()).isEqualTo(TaskStatus.PENDING);
            assertThat(saved.getId()).isNotNull();
        }

        @Test
        @DisplayName("the id in the output matches the id of the saved task")
        void outputIdMatchesSavedTaskId() {
            when(repository.save(any(Task.class)))
                    .thenAnswer(inv -> inv.getArgument(0));

            TaskOutput output = useCase.execute(input());

            ArgumentCaptor<Task> captor = ArgumentCaptor.forClass(Task.class);
            verify(repository).save(captor.capture());

            assertThat(output.id()).isEqualTo(captor.getValue().getId().id().toString());
        }

        @Test
        @DisplayName("does not touch the repository more than once")
        void doesNotCallOtherRepositoryMethods() {
            when(repository.save(any(Task.class)))
                    .thenAnswer(inv -> inv.getArgument(0));

            useCase.execute(input());

            verify(repository, times(1)).save(any(Task.class));
            verifyNoMoreInteractions(repository);
        }
    }

    @Nested
    @DisplayName("execute() — output is built from the input task, not the returned entity")
    class OutputSourceContract {

        @Test
        @DisplayName("uses the local task fields, not the object returned by save()")
        void outputBuiltFromLocalTaskNotReturnValue() {
            // The repository may return a different instance (e.g., a rehydrated
            // entity). Current impl builds the output from the *local* task, so
            // we pin that contract down explicitly.
            Task somethingElse = new Task("ignored", Optional.of("ignored"));
            when(repository.save(any(Task.class))).thenReturn(somethingElse);

            TaskOutput output = useCase.execute(input());

            assertThat(output.title()).isEqualTo("Write tests");
            assertThat(output.description()).contains("Cover CreateTaskUseCase");
            assertThat(output.id()).isNotEqualTo(somethingElse.getId().id().toString());
        }
    }
}