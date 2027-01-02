package SystemAlgorithms;
// Bloom filter tells with certaniity if a key is absent in a set and with a controlled probability tht a key might be present in the set
// it is a m bit array that uses K independent hash functions, for proper tuning of m and k WRT n (number of elements to be inserted)
// you can hit a 1% false positive rate at around 10 bits per key
// NO FALSE Negatives


//Algorithm: we will use a M bit array, intialised with 0 on all bits, for any add  new key, we will hash it K tmes and set the K bits to 1
//for mightContain(key) we will hash the key k times again and check if all k bits are set, if any bit is not set that the key is certainely missing, so no false negatives
//but if all K bits are set, the key might or might nit be present, so some % of false positives

//::NOTE:::Bloom filters do not support delete directly because clearing bits could create false negatives for other keys;

//False positives occur when enough other keys collectively happen to set the k bits a given key hashes to
//  and the probability of that is approximately (1 - e^(-kn/m))^k for n inserted items, min at k = (m/n)ln2 gives the ideal humber of ahhs fucntions for abdget of bits and inserted itemas
import java.util.BitSet;

public class  BloomFilter<T>{
    private final BitSet bits;
    private final int m; // no of bits
    private final int  k; // number of hash functions
    private int insertedCount; // for false positive rate estimation

    //for formulas used in this constructur refer to image in ../images/bloom-filter-cal.png

    public BloomFilter(int n, double fpr){
        //here fpr is the expected false positive rate
        this.m = Math.max(64, (int) Math.ceil(-n* Math.log(fpr)/ Math.pow(Math.log(2),2)));
        this.k = Math.max(1, (int)(m*Math.log(2)/n));
        this.bits = new BitSet(m);
         this.insertedCount = 0;
    }

    public void add (T Key){
        long[] h = hash128(Key);
         // h is an array with 2 values, h1 and h2, we will set bits starting from h1 to .. h1 + (k-1)*h2 in the bloom filter
         for(int i=0;i<k;i++){
             int indx = (int)(h[0] + i*h[1])%m;
             bits.set(indx);
         }
        insertedCount ++;
    }
    
    public boolean mightContain(T Key){
        long[] h = hash128(Key);
        for(int i=0;i<k;i++){
             int indx = (int)(h[0] + i*h[1])%m;
             //if any one bit is also not there, for sure we do not have this element
             if(!bits.get(indx)){
                return false;
             }
         }
         return true;
    }

    /** Analytic false positive rate for n inserted items. */
    public double falsePositiveRate(int n) {
        return Math.pow(1 - Math.exp(-((double) k * n) / m), k);
    }


    //produces 2 independnt 64 bits hashed from the obkects hash code
    private static long[] hash128(Object key){
        long h = key==null ? 0L : key.hashCode();
        long h1 = mix(h);
        long h2 = mix(h^0x9E3779B97F4A7C15L);
        return new long[] {h1, h2==0 ?1:h2};
    }

    private static long mix(long x){
         x ^= x >>> 33; x *= 0xff51afd7ed558ccdL;
        x ^= x >>> 33; x *= 0xc4ceb9fe1a85ec53L;
        x ^= x >>> 33; return x;
    }


    public static void main(){

}

}

