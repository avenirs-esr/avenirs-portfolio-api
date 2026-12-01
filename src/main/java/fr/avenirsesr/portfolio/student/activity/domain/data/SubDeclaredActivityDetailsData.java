package fr.avenirsesr.portfolio.student.activity.domain.data;

import fr.avenirsesr.portfolio.staff.activity.domain.model.Activity;
import java.util.UUID;

public record SubDeclaredActivityDetailsData(UUID subDeclaredActivityId, Activity subActivity) {}
