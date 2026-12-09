package fr.avenirsesr.portfolio.student.activity.infrastructure.adapter.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyIterable;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import fr.avenirsesr.portfolio.activity.infrastructure.fixture.ActivityFixture;
import fr.avenirsesr.portfolio.common.file.infrastructure.adapter.repository.FileJpaRepository;
import fr.avenirsesr.portfolio.skill.infrastructure.adapter.repository.SkillJpaRepository;
import fr.avenirsesr.portfolio.staff.activity.domain.model.Activity;
import fr.avenirsesr.portfolio.student.activity.domain.model.DeclaredActivity;
import fr.avenirsesr.portfolio.student.activity.domain.model.Feedback;
import fr.avenirsesr.portfolio.student.activity.domain.model.FeedbackAssociations;
import fr.avenirsesr.portfolio.student.activity.domain.model.enums.EFeedbackStatus;
import fr.avenirsesr.portfolio.student.activity.infrastructure.adapter.mapper.FeedbackMapper;
import fr.avenirsesr.portfolio.student.activity.infrastructure.adapter.model.FeedbackEntity;
import fr.avenirsesr.portfolio.student.experience.domain.model.DeclaredExperience;
import fr.avenirsesr.portfolio.student.experience.domain.model.enums.EExperienceType;
import fr.avenirsesr.portfolio.user.domain.model.Student;
import fr.avenirsesr.portfolio.user.infrastructure.adapter.mapper.StudentMapper;
import fr.avenirsesr.portfolio.user.infrastructure.adapter.model.StudentEntity;
import fr.avenirsesr.portfolio.user.infrastructure.adapter.repository.StudentJpaRepository;
import fr.avenirsesr.portfolio.user.infrastructure.fixture.StudentFixture;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class FeedbackDatabaseRepositoryTest {

  @Mock FeedbackJpaRepository jpaRepository;
  @Mock FileJpaRepository fileJpaRepository;
  @Mock StudentJpaRepository studentJpaRepository;
  @Mock SkillJpaRepository skillJpaRepository;

  @InjectMocks FeedbackDatabaseRepository repository;

  @Test
  void findById_resolves_the_student_of_the_declared_experience() {
    UUID feedbackId = UUID.randomUUID();
    Student student = StudentFixture.create().toModel();

    Feedback domain = aFeedbackWithDeclaredExperience(feedbackId, student);
    FeedbackEntity entity = FeedbackMapper.INSTANCE.fromDomain(domain);

    StudentEntity studentEntity = aStudentEntity(student);

    when(jpaRepository.findById(feedbackId)).thenReturn(Optional.of(entity));
    when(studentJpaRepository.findAllById(anyIterable())).thenReturn(List.of(studentEntity));

    Feedback loaded = repository.findById(feedbackId).orElseThrow();

    ArgumentCaptor<Iterable<UUID>> captor = ArgumentCaptor.forClass(Iterable.class);
    verify(studentJpaRepository).findAllById(captor.capture());
    assertThat(captor.getValue()).contains(student.getId());

    DeclaredExperience exp = loaded.getAssociations().declaredExperiences().get(0);
    assertThat(exp.getStudent()).isNotNull();
    assertThat(exp.getStudent().getId()).isEqualTo(student.getId());

    when(jpaRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
    assertThatCode(() -> repository.save(loaded)).doesNotThrowAnyException();
  }

  private Feedback aFeedbackWithDeclaredExperience(UUID feedbackId, Student student) {
    Activity activity = ActivityFixture.create().toModel();

    DeclaredExperience declaredExperience =
        DeclaredExperience.toDomain(
            UUID.randomUUID(),
            Instant.now(),
            Instant.now(),
            student,
            "Stage développeur",
            EExperienceType.PROFESSIONAL,
            "ACME",
            "IT",
            "Lyon",
            "Description",
            "Source",
            "Résumé",
            "https://example.org",
            "Résultat",
            LocalDate.now().minusMonths(2),
            LocalDate.now(),
            false);

    FeedbackAssociations associations =
        new FeedbackAssociations(List.of(), List.of(), List.of(declaredExperience), List.of());

    return Feedback.toDomain(
        feedbackId,
        Instant.now(),
        Instant.now(),
        DeclaredActivity.create(UUID.randomUUID(), student, activity, null, null, null, null, null),
        "Ma réflexion",
        "Très bon travail !",
        EFeedbackStatus.NEW,
        1,
        associations,
        List.of());
  }

  private StudentEntity aStudentEntity(Student student) {
    return StudentMapper.INSTANCE.fromDomain(student);
  }
}
