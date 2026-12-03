package io.github.qishr.cascara.common.security.verifier;


import java.io.IOException;
import java.io.InputStream;
import java.security.cert.CertificateException;
import java.security.cert.X509Certificate;
import java.util.List;

import io.github.qishr.cascara.common.diagnostic.message.GenericMessage;
import io.github.qishr.cascara.common.security.asn1.ASN1InputStream;
import io.github.qishr.cascara.common.security.asn1.encodingrules.ASN1Decoder;
import io.github.qishr.cascara.common.security.asn1.encodingrules.der.DERDecoder;
import io.github.qishr.cascara.common.security.asn1.types.ASN1Tag;
import io.github.qishr.cascara.common.security.asn1.types.constructed.ASN1Sequence;
import io.github.qishr.cascara.common.security.asn1.types.constructed.ASN1Set;
import io.github.qishr.cascara.common.security.asn1.types.constructed.ASN1TaggedObject;
import io.github.qishr.cascara.common.security.asn1.types.primitive.ASN1ObjectIdentifier;
import io.github.qishr.cascara.common.security.cms.CertificateSet;
import io.github.qishr.cascara.common.security.cms.SignedData;
import io.github.qishr.cascara.common.security.exception.SignatureException;
import io.github.qishr.cascara.common.security.policy.SignatureStatus;

public class SignatureBlock {
    private List<X509Certificate> certificates;
    private SignedData sd;

    public SignatureBlock(InputStream in) {
        loadCerts(in);
    }

    public List<X509Certificate> getCertificates() {
        return certificates;
    }

    public SignedData getSignedData() {
        return sd;
    }

    private void loadCerts(InputStream in) {
        ASN1Decoder dec = new DERDecoder();
        try (ASN1InputStream ais = new ASN1InputStream(dec, in)) {
            ASN1Sequence seq = ais.readObject();

            // A simple wrapper that checks the structure an calls SignedData.parse
            sd = signedDataOrNull(seq);
            if (sd == null) {
                // TODO: Better exception
                throw new SignatureException(SignatureStatus.INVALID_SIGNATURE, GenericMessage.ERROR, "Unable to load signed data");
            }

            // 1. Parse the tagged object as an implicit ASN1Set
            ASN1Set certSet = sd.certificates().getObject(ASN1Tag.SET);

            // 2. Parse the CertificateSet from the ASN1Set
            CertificateSet certificateSet = CertificateSet.parse(certSet);

            certificates = certificateSet.certificates()
                .stream()
                .map(c -> {
                    try {
                        return c.toX509Certificate();
                    } catch (CertificateException e) {
                        // TODO: Better exception
                        e.printStackTrace();
                        return null;
                    }
                })
                .toList();
        } catch (IOException e) {
            // TODO: Better exception
            throw new SignatureException(e, SignatureStatus.INVALID_SIGNATURE, GenericMessage.ERROR, e.getMessage());
        }
    }

    public static SignedData signedDataOrNull(ASN1Sequence seq) {
        // OID 1.2.840.113549
        if (seq.size() > 0 && seq.get(1) instanceof ASN1TaggedObject tagged) {
            if (tagged.getObject() instanceof ASN1Sequence certSeq) {
                SignedData signed = signedData(certSeq);
                return signed;
            }
        }
        return null;
    }

    private static SignedData signedData(ASN1Sequence seq) {
        if (seq.size() > 3 && seq.get(2) instanceof ASN1Sequence oidSeq) {
            if (oidSeq.size() > 0 && oidSeq.get(0) instanceof ASN1ObjectIdentifier oid) {
                if (oid.getValue().startsWith("1.2.840.113549.")) {
                    SignedData signed = SignedData.parse(seq);
                    return signed;
                }
            }
        }
        return null;
    }

}
