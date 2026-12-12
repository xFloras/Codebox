package pl.stud.Codebox;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import pl.stud.Codebox.config.RabbitConfig;
import pl.stud.Codebox.dto.SubmissionMessage;
import pl.stud.Codebox.models.Language;
import pl.stud.Codebox.models.Submission;
import pl.stud.Codebox.models.SubmissionStatus;
import pl.stud.Codebox.service.DeadLetterReceiver;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.awaitility.Awaitility.await;

public class DeadLetterTest  extends AbstractIntegrationTest {

    @Autowired RabbitTemplate rabbitTemplate;
    @Autowired DeadLetterReceiver deadLetterReceiver;



    @Test
    void deadLetterSubmissionIsMarkedInternalError() throws Exception {
        Submission s = submissions.saveSubmission();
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
        Submission s = submissions.saveSubmission(status);
        long id = s.getId();

        rabbitTemplate.convertAndSend(RabbitConfig.DLX_NAME, Language.JAVA.toString().toLowerCase(), new SubmissionMessage(id));

        await().during(Duration.ofSeconds(2)).atMost(Duration.ofSeconds(3)).untilAsserted(() -> {
            assertThat(submissionRepository.findById(id).orElseThrow()
                    .getStatus()).isEqualTo(status);
        });
    }

    @Test
    void missingSubmissionIsIgnored() {
        assertThatCode(() -> deadLetterReceiver.receive(new SubmissionMessage(-128L)))
                .doesNotThrowAnyException();
    }



}
