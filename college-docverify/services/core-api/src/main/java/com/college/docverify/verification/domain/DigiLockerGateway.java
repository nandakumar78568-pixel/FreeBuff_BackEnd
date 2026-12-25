package com.college.docverify.verification.domain;

import java.time.Instant;
import java.util.List;

/**
 * Port for the DigiLocker / API Setu requester API (OAuth 2.0 consent flow, v1.12):
 * authorize redirect, code exchange, issued-document list and file fetch.
 * Implemented in verification.infrastructure.
 */
public interface DigiLockerGateway {

    /** True when client id, client secret and redirect URI are set. */
    boolean configured();

    /** Browser URL of the DigiLocker consent page for this state and PKCE challenge. */
    String authorizeUrl(String state, String codeChallenge);

    /** Turns an authorization code into an access token (and a refresh token when DigiLocker gives one). */
    LinkedToken exchange(String code, String codeVerifier);

    /** Gets a new access token from the stored refresh token. */
    LinkedToken refresh(String refreshToken);

    /** The applicant's issued documents in DigiLocker. Needs the access token. */
    List<IssuedDocument> listIssued(String accessToken);

    /** The bytes of one issued document, by its DigiLocker URI. Needs the access token. */
    byte[] fetchFile(String accessToken, String uri);

    /** Token answer from DigiLocker. expiresAt and consentValidTill may be null when DigiLocker does not send them. */
    record LinkedToken(String accessToken, String refreshToken, Instant expiresAt, Instant consentValidTill) {
    }

    /** One item of GET /public/oauth2/2/files/issued. */
    record IssuedDocument(String uri, String name, String doctype, String issuer, String mime, String date) {
    }
}
