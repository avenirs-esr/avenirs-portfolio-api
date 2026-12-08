package fr.avenirsesr.portfolio.staff.activity.domain.model;

import fr.avenirsesr.portfolio.common.file.domain.model.FileContent;

public record DraftFileUpload(String fileName, String mimeType, long size, FileContent content) {}
