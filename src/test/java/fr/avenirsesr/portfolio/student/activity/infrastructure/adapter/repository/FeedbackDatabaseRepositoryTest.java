package fr.avenirsesr.portfolio.student.activity.infrastructure.adapter.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyIterable;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import fr.avenirsesr.portfolio.activity.infrastructure.fixture.ActivityFixture;
import fr.avenirsesr.portfolio.common.file.domain.model.File;
import fr.avenirsesr.portfolio.common.file.infrastructure.adapter.mapper.FileMapper;
import fr.avenirsesr.portfolio.common.file.infrastructure.adapter.repository.FileJpaRepository;
import fr.avenirsesr.portfolio.skill.infrastructure.adapter.repository.SkillJpaRepository;
import fr.avenirsesr.portfolio.staff.activity.domain.model.Activity;
import fr.avenirsesr.portfolio.student.activity.domain.model.DeclaredActivity;
import fr.avenirsesr.portfolio.student.activity.domain.model.Feedback;
import fr.avenirsesr.portfolio.student.activity.domain.model.FeedbackAssociations;
import fr.avenirsesr.portfolio.student.activity.domain.model.SubActivityAssociations;
import fr.avenirsesr.portfolio.student.activity.domain.model.enums.EFeedbackStatus;
import fr.avenirsesr.portfolio.student.activity.infrastructure.adapter.mapper.FeedbackMapper;
import fr.avenirsesr.portfolio.student.activity.infrastructure.adapter.model.FeedbackEntity;
import fr.avenirsesr.portfolio.student.experience.domain.model.DeclaredExperience;
import fr.avenirsesr.portfolio.student.experience.domain.model.enums.EExperienceType;
import fr.avenirsesr.portfolio.student.trace.domain.model.Trace;
import fr.avenirsesr.portfolio.student.trace.infrastructure.fixture.TraceFixture;
import fr.avenirsesr.portfolio.user.domain.model.Student;
import fr.avenirsesr.portfolio.user.infrastructure.adapter.mapper.StudentMapper;
import fr.avenirsesr.portfolio.user.infrastructure.adapter.model.StudentEntity;
import fr.avenirsesr.portfolio.user.infrastructure.adapter.repository.StudentJpaRepository;
import fr.avenirsesr.portfolio.user.infrastructure.fixture.StudentFixture;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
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
  void save_resolves_the_student_of_the_declared_experience() {
    UUID feedbackId = UUID.randomUUID();
    Student student = StudentFixture.create().toModel();

    Feedback domain = aFeedbackWithDeclaredExperience(feedbackId, student);
    FeedbackEntity entity = FeedbackMapper.INSTANCE.fromDomain(domain);

    StudentEntity studentEntity = aStudentEntity(student);

    when(jpaRepository.save(any())).thenReturn(entity);
    when(studentJpaRepository.findAllByIdIn(anyCollection())).thenReturn(List.of(studentEntity));

    Feedback loaded = repository.save(domain);

    ArgumentCaptor<Collection<UUID>> captor = ArgumentCaptor.forClass(Collection.class);
    verify(studentJpaRepository).findAllByIdIn(captor.capture());
    assertThat(captor.getValue()).contains(student.getId());

    DeclaredExperience exp = loaded.getAssociations().declaredExperiences().get(0);
    assertThat(exp.getStudent()).isNotNull();
    assertThat(exp.getStudent().getId()).isEqualTo(student.getId());

    when(jpaRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
    assertThatCode(() -> repository.save(loaded)).doesNotThrowAnyException();
  }

  @Test
  void save_resolves_the_students_and_files_of_the_sub_activity_snapshots() {
    UUID feedbackId = UUID.randomUUID();
    Student student = StudentFixture.create().toModel();
    Trace trace = TraceFixture.create().withStudent(student).toModel();
    File attachment = trace.getAttachment().orElseThrow();
    Feedback domain = aFeedbackWithDeclaredExperience(feedbackId, student);
    DeclaredExperience declaredExperience =
        domain.getAssociations().declaredExperiences().getFirst();
    domain.setAssociations(
        new FeedbackAssociations(
            List.of(),
            List.of(),
            List.of(),
            List.of(),
            List.of(
                SubActivityAssociations.create(
                    UUID.randomUUID(), List.of(trace), List.of(), List.of(declaredExperience)))));
    FeedbackEntity entity = FeedbackMapper.INSTANCE.fromDomain(domain);

    when(jpaRepository.save(any())).thenReturn(entity);
    when(studentJpaRepository.findAllByIdIn(anyCollection()))
        .thenReturn(List.of(aStudentEntity(student)));
    when(fileJpaRepository.findAllById(anyIterable()))
        .thenReturn(List.of(FileMapper.INSTANCE.fromDomain(attachment)));

    Feedback loaded = repository.save(domain);

    SubActivityAssociations subAssociations = loaded.getAssociations().subAssociations().get(0);
    Trace loadedTrace = subAssociations.getTraces().get(0);
    assertThat(loadedTrace.getStudent().getId()).isEqualTo(student.getId());
    assertThat(loadedTrace.getAttachment()).map(File::getId).contains(attachment.getId());
    assertThat(subAssociations.getDeclaredExperiences().get(0).getStudent().getId())
        .isEqualTo(student.getId());

    when(jpaRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
    assertThatCode(() -> repository.save(loaded)).doesNotThrowAnyException();
  }

  @Test
  void saveAll_resolves_the_students_of_all_the_feedbacks_with_one_query() {
    Student student = StudentFixture.create().toModel();
    Student otherStudent = StudentFixture.create().toModel();
    var feedbacks =
        List.of(
            aFeedbackWithDeclaredExperience(UUID.randomUUID(), student),
            aFeedbackWithDeclaredExperience(UUID.randomUUID(), otherStudent));

    when(jpaRepository.saveAll(anyList()))
        .thenReturn(feedbacks.stream().map(FeedbackMapper.INSTANCE::fromDomain).toList());
    when(studentJpaRepository.findAllByIdIn(anyCollection()))
        .thenReturn(List.of(aStudentEntity(student), aStudentEntity(otherStudent)));

    var loaded = repository.saveAll(feedbacks);

    ArgumentCaptor<Collection<UUID>> captor = ArgumentCaptor.forClass(Collection.class);
    verify(studentJpaRepository).findAllByIdIn(captor.capture());
    assertThat(captor.getValue()).containsExactlyInAnyOrder(student.getId(), otherStudent.getId());
    assertThat(loaded)
        .extracting(
            feedback ->
                feedback.getAssociations().declaredExperiences().getFirst().getStudent().getId())
        .containsExactly(student.getId(), otherStudent.getId());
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
        new FeedbackAssociations(
            List.of(), List.of(), List.of(declaredExperience), List.of(), List.of());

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
