package com.college.docverify.reporting.api;

import com.college.docverify.reporting.application.CertificateQueries;
import com.college.docverify.reporting.application.PublicCertificateView;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** No login: anyone who holds a certificate code can check that the admission is approved. */
@RestController
@RequestMapping("/api/v1/public/certificates")
public class PublicCertificateController {

    private final CertificateQueries queries;

    public PublicCertificateController(CertificateQueries queries) {
        this.queries = queries;
    }

    @GetMapping("/{code}")
    public PublicCertificateView check(@PathVariable String code) {
        return queries.check(code);
    }
}
