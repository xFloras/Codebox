package pl.stud.Codebox.helpers;


import lombok.RequiredArgsConstructor;
import org.springframework.test.web.servlet.MockMvc;
import pl.stud.Codebox.dto.ProblemResponse;
import pl.stud.Codebox.models.*;
import pl.stud.Codebox.repository.ProblemRepository;
import pl.stud.Codebox.repository.SubmissionRepository;
import tools.jackson.databind.ObjectMapper;

@RequiredArgsConstructor
public class SubmissionHelpers {
    private final SubmissionRepository submissionRepository;
    private final ProblemRepository problemRepository;
    private final ProblemHelpers problems;
    private final AuthHelpers auth;

    private static final String A_PLUS_B = """
        import java.util.*;
        public class Main { public static void main(String[] a) {
            Scanner s = new Scanner(System.in);
            while (s.hasNextLong()) System.out.println(s.nextLong() + s.nextLong());
        } }
        """;

    public Submission saveSubmission(SubmissionStatus status) throws Exception {
        User user = auth.createUser();
        String admin = auth.adminToken();
        ProblemResponse response = problems.createProblem(admin, 2000, 256);
        Problem problem = problemRepository.findBySlug(response.slug()).orElseThrow();
        return submissionRepository.save(Submission.builder()
                .user(user)
                .status(status)
                .problem(problem)
                .language(Language.JAVA)
                .code(A_PLUS_B)
                .build());
    }

    public Submission saveSubmission() throws Exception {
        return saveSubmission(SubmissionStatus.PENDING);
    }

}
