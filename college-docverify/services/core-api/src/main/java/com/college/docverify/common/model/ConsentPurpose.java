package com.college.docverify.common.model;

/** The stated purposes an applicant gives consent for (DPDP Act). Each purpose is consented to separately. */
public enum ConsentPurpose {
    ADMISSION_PROCESSING,    // checking my documents and handling my application
    DIGILOCKER_FETCH,        // fetching my documents from DigiLocker (Part 5)
    COMMUNICATIONS           // sending me notices by email and SMS
}