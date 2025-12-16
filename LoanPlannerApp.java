import java.io.*;
import java.util.*;

/* ================= DOMAIN ================= */

class Installment implements Serializable {
    int month;
    double emi, interest, principal, balance;

    Installment(int month, double emi, double interest,
                double principal, double balance) {
        this.month = month;
        this.emi = emi;
        this.interest = interest;
        this.principal = principal;
        this.balance = balance;
    }
}

class Prepayment implements Serializable {
    int month;
    double amount;

    Prepayment(int month, double amount) {
        this.month = month;
        this.amount = amount;
    }
}

/* ================= STRATEGY ================= */

interface RatePolicy {
    double monthlyRate(double annualRate);
}

class FixedRatePolicy implements RatePolicy {
    public double monthlyRate(double annualRate) {
        return annualRate / 12.0 / 100.0;
    }
}

/* ================= EXCEPTIONS ================= */

class InvalidTenureException extends RuntimeException {
    InvalidTenureException(String msg) {
        super(msg);
    }
}

class PrepaymentExceedsBalanceException extends RuntimeException {
    PrepaymentExceedsBalanceException(String msg) {
        super(msg);
    }
}

/* ================= ABSTRACT LOAN ================= */

abstract class Loan implements Serializable {
    protected double principal;
    protected double annualRate;
    protected int tenure;
    protected RatePolicy ratePolicy;
    protected List<Prepayment> prepayments = new ArrayList<>();

    Loan(double principal, double annualRate, int tenure, RatePolicy ratePolicy) {
        if (tenure <= 0)
            throw new InvalidTenureException("Tenure must be positive");
        this.principal = principal;
        this.annualRate = annualRate;
        this.tenure = tenure;
        this.ratePolicy = ratePolicy;
    }

    public void addPrepayment(int month, double amount) {
        prepayments.add(new Prepayment(month, amount));
    }

    protected double calculateEMI() {
        double r = ratePolicy.monthlyRate(annualRate);
        if (r == 0)
            return principal / tenure;

        return principal * r * Math.pow(1 + r, tenure)
                / (Math.pow(1 + r, tenure) - 1);
    }

    public abstract List<Installment> generateSchedule(boolean applyPrepayment);
}

/* ================= LOAN TYPES ================= */

class HomeLoan extends Loan {
    HomeLoan(double principal, double annualRate, int tenure) {
        super(principal, annualRate, tenure, new FixedRatePolicy());
    }

    public List<Installment> generateSchedule(boolean applyPrepayment) {
        return LoanUtil.generate(this, applyPrepayment);
    }
}

/* ================= UTIL ================= */

class LoanUtil {

    static List<Installment> generate(Loan loan, boolean applyPrepayment) {

        List<Installment> schedule = new ArrayList<>();
        double balance = loan.principal;
        double r = loan.ratePolicy.monthlyRate(loan.annualRate);
        double emi = loan.calculateEMI();

        for (int m = 1; m <= loan.tenure && balance > 0; m++) {

            double interest = balance * r;
            double principalPaid = emi - interest;

            if (principalPaid > balance)
                principalPaid = balance;

            balance -= principalPaid;

            if (applyPrepayment) {
                for (Prepayment p : loan.prepayments) {
                    if (p.month == m) {
                        if (p.amount > balance)
                            throw new PrepaymentExceedsBalanceException(
                                    "Prepayment exceeds balance in month " + m);
                        balance -= p.amount;
                    }
                }
            }

            if (balance < 0)
                balance = 0;

            schedule.add(
                new Installment(m, emi, interest, principalPaid, balance));
        }
        return schedule;
    }
}

/* ================= CSV INPUT ================= */

class CSVInputReader {

    static Loan readLoan(String fileName) throws Exception {

        System.out.println("Reading CSV file: " + fileName);

        BufferedReader br = new BufferedReader(new FileReader(fileName));
        String line = br.readLine(); // header

        if (line == null) {
            br.close();
            throw new RuntimeException("CSV file is empty");
        }

        Loan loan = null;

        while ((line = br.readLine()) != null) {

            String[] data = line.split(",");
            if (data.length != 5)
                throw new RuntimeException("Invalid CSV format: " + line);

            String loanType = data[0].trim();
            double amount = Double.parseDouble(data[1]);
            int tenure = Integer.parseInt(data[2]);
            int preMonth = Integer.parseInt(data[3]);
            double preAmount = Double.parseDouble(data[4]);

            if (loan == null) {
                if (!loanType.equalsIgnoreCase("home"))
                    throw new RuntimeException("Only home loan supported now");
                loan = new HomeLoan(amount, 6.0, tenure);
            }

            loan.addPrepayment(preMonth, preAmount);
        }

        br.close();
        return loan;
    }
}

/* ================= REPORTS ================= */

class ReportBuilder {

    static void exportCSV(List<Installment> schedule)
            throws Exception {

        try (PrintWriter pw = new PrintWriter("amortization.csv")) {

            pw.println("Month,EMI,Interest,Principal,Balance");
            for (Installment i : schedule) {
                pw.printf("%d,%.2f,%.2f,%.2f,%.2f%n",
                        i.month, i.emi,
                        i.interest, i.principal, i.balance);
            }
        }
    }

    static void exportSavings(double saved)
            throws Exception {

        try (PrintWriter pw = new PrintWriter("interest_saved.txt")) {
            pw.println("Interest Saved: ₹" +
                    String.format("%.2f", saved));
        }
    }
}

/* ================= MAIN ================= */

public class LoanPlannerApp {

    public static void main(String[] args) {

        try {
            System.out.println("=== Loan Planner Started ===");

            // DEFAULT CSV FILE (NO ARGUMENT REQUIRED)
            String csvFile = "loan_input.csv";

            Loan loan = CSVInputReader.readLoan(csvFile);

            List<Installment> normal =
                    loan.generateSchedule(false);
            List<Installment> prepaid =
                    loan.generateSchedule(true);

            double interestNormal = 0;
            double interestPrepaid = 0;

            for (Installment i : normal)
                interestNormal += i.interest;

            for (Installment i : prepaid)
                interestPrepaid += i.interest;

            double saved = interestNormal - interestPrepaid;

            ReportBuilder.exportCSV(prepaid);
            ReportBuilder.exportSavings(saved);

            ObjectOutputStream oos =
                new ObjectOutputStream(
                    new FileOutputStream("loan.ser"));
            oos.writeObject(loan);
            oos.close();

            System.out.println("OUTPUT FILES GENERATED SUCCESSFULLY");

        } catch (Exception e) {
            System.out.println("ERROR OCCURRED:");
            e.printStackTrace();
        }
    }
}