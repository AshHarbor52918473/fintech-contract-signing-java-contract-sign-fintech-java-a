public final class ContractSigningServiceTest {
    public static void main(String[] args) {
        ContractSigningService service = new ContractSigningService(null, "fintech-contracts");
        var sign = service.decide(new ContractSigningService.PaymentEvent("p1", "c1", 120000, 0.18));
        var review = service.decide(new ContractSigningService.PaymentEvent("p2", "c2", 120000, 0.61));
        if (sign != ContractSigningService.Decision.SIGN || review != ContractSigningService.Decision.REVIEW) throw new AssertionError("risk decision changed");
        System.out.println("PASS: payment risk decision selects signing or review");
    }
}
