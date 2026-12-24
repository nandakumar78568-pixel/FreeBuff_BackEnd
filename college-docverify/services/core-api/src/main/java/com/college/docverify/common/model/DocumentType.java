package com.college.docverify.common.model;

/** The kinds of document an applicant can be asked for. */
public enum DocumentType {
    TENTH_MARKSHEET(true),
    TWELFTH_MARKSHEET(true),
    DEGREE_CERTIFICATE(true),
    DIPLOMA_CERTIFICATE(true),
    TRANSFER_CERTIFICATE(true),
    COMMUNITY_CERTIFICATE(true),
    INCOME_CERTIFICATE(true),
    ENTRANCE_SCORE_CARD(true),
    ID_PROOF(true),
    PHOTO(false),        // images only
    SIGNATURE(false);    // images only

    private final boolean pdfAllowed;

    DocumentType(boolean pdfAllowed) {
        this.pdfAllowed = pdfAllowed;
    }

    public boolean pdfAllowed() {
        return pdfAllowed;
    }
}