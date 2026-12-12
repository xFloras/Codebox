package pl.stud.Codebox.service;

import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import pl.stud.Codebox.dto.SubmissionMessage;
import pl.stud.Codebox.models.SubmissionStatus;
import pl.stud.Codebox.repository.SubmissionRepository;

import java.time.Instant;

@Component
@Slf4j
@RequiredArgsConstructor
public class DeadLetterReceiver {

    private final SubmissionRepository submissionRepository;

    @Transactional
    @RabbitListener(queues = "submissions.java.dlq")
    public void receive(SubmissionMessage message) {
        submissionRepository.findById(message.submissionId()).ifPresentOrElse(sub
                -> { if(sub.getStatus() == SubmissionStatus.PENDING || sub.getStatus() == SubmissionStatus.RUNNING) {
                                sub.setStatus(SubmissionStatus.INTERNAL_ERROR);
                                sub.setFinishedAt(Instant.now());
                        }
                    }, () -> log.warn("Submission {} not found", message.submissionId()));
    }



}
