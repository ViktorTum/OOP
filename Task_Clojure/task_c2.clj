(ns task-c2)

(defn- sieve [candidate composites]
  (lazy-seq
    (loop [n candidate, table composites]
      (if-let [factors (get table n)]
        (recur (inc' n)
               (reduce (fn [t p]
                         (update t (+' n p) (fnil conj []) p))
                       (dissoc table n) factors))
        (cons n (sieve (inc' n) (assoc table (*' n n) [n])))))))

(def primes
  "An unbounded lazy Sieve of Eratosthenes. Composite entries hold their prime factors."
  (sieve 2N {}))
