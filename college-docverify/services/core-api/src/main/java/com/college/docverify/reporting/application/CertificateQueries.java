package com.college.docverify.reporting.application;

import com.college.docverify.admission.application.ApplicationLookup;
import com.college.docverify.admission.application.ApplicationQueries;
import com.college.docverify.admission.application.ApplicationView;
import com.college.docverify.common.error.DocVerifyException;
import com.college.docverify.common.security.CurrentUser;
import com.college.docverify.reporting.domain.PublicCertificate;
import com.college.docverify.reporting.domain.PublicCertificateRepository;
import java.util.Locale;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The public certificate check (no login) and the private lookup of one application's code. */
@Service
public class CertificateQueries {

    private final PublicCertificateRepository certificates;
    private final ApplicationQueries applications;
    private final ApplicationLookup access;

    public CertificateQueries(PublicCertificateRepository certificates, ApplicationQueries applications,
            ApplicationLookup access) {
        this.certificates = certificates;
        this.applications = applications;
        this.access = access;
    }

    @Transactional(readOnly = true)
    public PublicCertificateView check(String rawCode) {
        if (rawCode == null || rawCode.isBlank()) {
            throw DocVerifyException.notFound("Certificate not found.");
        }
        PublicCertificate certificate = certificates.findByCode(rawCode.trim().toUpperCase(Locale.ROOT))
                .orElseThrow(() -> DocVerifyException.notFound("Certificate not found."));
        ApplicationView application = applications.applicationForSystem(certificate.getApplicationId());
        String status = "APPROVED".equals(application.statusName()) ? "VALID" : "NOT_VALID";
        return new PublicCertificateView(certificate.getCode(), status, application.categoryCode(),
                application.year(), maskName(application.applicantName()), certificate.getIssuedAt());
    }

    @Transactional(readOnly = true)
    public CertificateView forApplication(CurrentUser me, UUID applicationId) {
        access.requireReadable(me, applicationId);
        PublicCertificate certificate = certificates.findByApplication(applicationId)
                .orElseThrow(() -> DocVerifyException.notFound(
                        "No certificate has been issued for this application."));
        return new CertificateView(applicationId, certificate.getCode(), certificate.getIssuedAt(),
                "/api/v1/public/certificates/" + certificate.getCode());
    }

    /** First name plus the first letter of the last name: "Asha Kumari" -> "Asha K." */
    static String maskName(String name) {
        if (name == null || name.isBlank()) {
            return "Applicant";
        }
        String[] parts = name.trim().split("\\s+");
        if (parts.length == 1) {
            return parts[0].substring(0, 1) + "***";
        }
        return parts[0] + " " + parts[parts.length - 1].substring(0, 1) + ".";
    }
}
