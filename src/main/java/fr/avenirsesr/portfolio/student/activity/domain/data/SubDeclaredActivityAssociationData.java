package fr.avenirsesr.portfolio.student.activity.domain.data;

import fr.avenirsesr.portfolio.student.activity.domain.model.DeclaredActivity;
import java.util.UUID;

public record SubDeclaredActivityAssociationData(
    UUID associationId, DeclaredActivity subDeclaredActivity) {}
