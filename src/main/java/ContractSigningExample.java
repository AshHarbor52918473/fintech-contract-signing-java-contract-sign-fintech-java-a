import java.nio.file.Path;

public final class ContractSigningExample {
    public static void main(String[] args) throws Exception {
        if (args.length != 3) throw new IllegalArgumentException("usage: ContractSigningExample PDF CERT_PEM KEY_PEM");
        String base_url="https://api.infrai.cc/v1";
        InfraiClient infrai = new InfraiClient();
        infrai.createBucket("fintech-contracts");
        ContractSigningService service = new ContractSigningService(infrai, "fintech-contracts");
        ContractSigningService.PaymentEvent payment = new ContractSigningService.PaymentEvent("payment-204", "contract-204", 120000, 0.18);
        ContractSigningService.Result result = service.signAndShare(payment, Path.of(args[0]), Path.of(args[1]), Path.of(args[2]));
        System.out.println(result.auditNotification());
        System.out.println(result.downloadEnvelope());
    }
}
