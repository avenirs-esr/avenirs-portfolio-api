package fr.avenirsesr.portfolio.student.association.domain.data;

import java.util.List;
import java.util.UUID;

public record AssociationSearchResultData(
    UUID id,
    String title,
    String category,
    boolean disabled,
    boolean limitReached,
    String description,
    List<AssociationSearchResultData> children) {

  public AssociationSearchResultData(
      UUID id,
      String title,
      String category,
      boolean disabled,
      boolean limitReached,
      String description) {
    this(id, title, category, disabled, limitReached, description, List.of());
  }

  public AssociationSearchResultData(
      UUID id, String title, String category, boolean disabled, String description) {
    this(id, title, category, disabled, false, description);
  }

  public AssociationSearchResultData(UUID id, String title, String category, boolean disabled) {
    this(id, title, category, disabled, null);
  }
}
