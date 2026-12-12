package pl.stud.Codebox;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import pl.stud.Codebox.config.RabbitConfig;
import pl.stud.Codebox.dto.ProblemResponse;
import pl.stud.Codebox.dto.SubmissionMessage;
import pl.stud.Codebox.models.*;
import pl.stud.Codebox.repository.ProblemRepository;
import pl.stud.Codebox.repository.SubmissionRepository;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

public class DeadLetterTest  extends AbstractIntegrationTest {

    @Autowired RabbitTemplate rabbitTemplate;
    @Autowired SubmissionRepository submissionRepository;
    @Autowired ProblemRepository problemRepository;

    private static final String A_PLUS_B = """
        import java.util.*;
        public class Main { public static void main(String[] a) {
            Scanner s = new Scanner(System.in);
            while (s.hasNextLong()) System.out.println(s.nextLong() + s.nextLong());
        } }
        """;


    @Test
    void deadLetterSubmissionIsMarkedInternalError() throws Exception {
        User user = auth.createUser();
        String admin = auth.adminToken();
        ProblemResponse response = problems.createProblem(admin, 2000, 256);
        Problem problem = problemRepository.findBySlug(response.slug()).orElseThrow();
        Submission s = submissionRepository.save(Submission.builder()
                .user(user)
                .problem(problem)
                .language(Language.JAVA)
                .code(A_PLUS_B)
                .build());
        long id = s.getId();

        rabbitTemplate.convertAndSend(RabbitConfig.DLX_NAME, Language.JAVA.toString().toLowerCase(), new SubmissionMessage(id));

        await().atMost(Duration.ofSeconds(10)).untilAsserted(() -> {
            assertThat(submissionRepository.findById(id).orElseThrow()
                    .getStatus()).isEqualTo(SubmissionStatus.INTERNAL_ERROR);
        });
    }

    @ParameterizedTest
    @EnumSource(value = SubmissionStatus.class, names = {"SUCCESS", "FAILED", "COMPILE_ERROR", "INTERNAL_ERROR"})
    void finishedSubmissionIsNotOverWritten(SubmissionStatus status) throws Exception {

        User user = auth.createUser();
        String admin = auth.adminToken();
        ProblemResponse response = problems.createProblem(admin, 2000, 256);
        Problem problem = problemRepository.findBySlug(response.slug()).orElseThrow();
        Submission s = submissionRepository.save(Submission.builder()
                .user(user)
                .status(status)
                .problem(problem)
                .language(Language.JAVA)
                .code(A_PLUS_B)
                .build());
        long id = s.getId();

        rabbitTemplate.convertAndSend(RabbitConfig.DLX_NAME, Language.JAVA.toString().toLowerCase(), new SubmissionMessage(id));

        await().during(Duration.ofSeconds(2)).atMost(Duration.ofSeconds(3)).untilAsserted(() -> {
            assertThat(submissionRepository.findById(id).orElseThrow()
                    .getStatus()).isEqualTo(status);
        });

    }
}
