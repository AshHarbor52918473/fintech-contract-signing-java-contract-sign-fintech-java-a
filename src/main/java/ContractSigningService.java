import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public final class ContractSigningService {
    public enum Decision { SIGN, REVIEW }
    public record PaymentEvent(String paymentId, String contractId, long amountCents, double riskScore) { }
    public record Result(Decision decision, String auditNotification, String downloadEnvelope) { }

    private final InfraiClient infrai;
    private final String bucket;

    public ContractSigningService(InfraiClient infrai, String bucket) { this.infrai = infrai; this.bucket = bucket; }

    public Decision decide(PaymentEvent payment) {
        return payment.amountCents() <= 200000 && payment.riskScore() < 0.35 ? Decision.SIGN : Decision.REVIEW;
    }

    public Result signAndShare(PaymentEvent payment, Path pdf, Path cert, Path key) throws IOException, InterruptedException {
        Decision decision = decide(payment);
        String objectKey = "contracts/" + payment.contractId() + ".pdf";
        if (decision == Decision.REVIEW) return new Result(decision, audit(payment, decision, objectKey), "");
        byte[] signedPdf = infrai.sign(Files.readAllBytes(pdf), Files.readAllBytes(cert), Files.readAllBytes(key), payment.paymentId());
        infrai.put(bucket, objectKey, signedPdf, payment.paymentId());
        String link = infrai.presignGet(bucket, objectKey);
        return new Result(decision, audit(payment, decision, objectKey), link);
    }

    private String audit(PaymentEvent payment, Decision decision, String objectKey) {
        return "contract=" + payment.contractId() + "; payment=" + payment.paymentId() + "; decision=" + decision + "; object=" + objectKey;
    }
}
