// M1. The same seed repeats the same random sequence for the pond, fire and alarm.
// Keep these numbers fixed for replay. CourseForest sets the pond size and timing.
public class SeedDice {
    private long seed;

    public SeedDice(long seed) {
        this.seed = seed;
    }

    // Each roll takes one fixed step. A long can wrap around here on purpose.
    private long advance() {
        seed -= 7046029254386353131L;
        return seed;
    }

    // Take the first digits of a 64-digit binary number. A negative long starts
    // with 1. Doubling removes that first digit and brings the next one forward.
    private long firstDigits(long number, int count) {
        long result = 0;
        for (int i = 0; i < count; i++) {
            result = result * 2;
            if (number < 0) result++;
            number *= 2;
        }
        return result;
    }

    // Mix two copies of the digits, one starting "gap" places later.
    // Different digits give 1 and equal digits give 0.
    private long mix(long number, int gap) {
        boolean[] digits = new boolean[64];
        long result = 0;
        for (int i = 0; i < 64; i++) {
            digits[i] = number < 0;
            boolean earlier = i >= gap && digits[i - gap];
            result = result * 2;
            if (digits[i] != earlier) result++;
            number *= 2;
        }
        return result;
    }

    // Scale a random fraction to the interval from low up to, but excluding, high.
    public double decimal(double low, double high) {
        long n = mix(advance(), 30) * -4658895280553007687L;
        n = mix(n, 27) * -7723592293110705685L;
        double fraction = firstDigits(mix(n, 31), 53) / Math.pow(2, 53);
        return low + fraction * (high - low);
    }

    private long roll() {
        long n = mix(advance(), 33) * 7109453100751455733L;
        n = mix(n, 28) * -3808689974395783757L;
        return firstDigits(n, 32);
    }

    // Give each index an equal chance from 0 to size - 1. For uneven groups,
    // use 31 bits and reject the incomplete group at the end.
    public int index(int size) {
        long total = 2147483648L;
        if (total % size == 0) return (int) (roll() % size);
        long limit = total - total % size;
        long choice = roll() / 2;
        while (choice >= limit) {
            choice = roll() / 2;
        }
        return (int) (choice % size);
    }
}
