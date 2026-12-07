(ns task-c5)

(defn- counted-transaction [stats f]
  (swap! (:transactions stats) inc)
  (dosync
    ;; An atom records every evaluation, including STM retries.
    (swap! (:starts stats) inc)
    (f)))

(defn- acquire-forks [forks philosopher stats delay-ms]
  (let [left (nth forks philosopher)
        right (nth forks (mod (inc philosopher) (count forks)))]
    (loop []
      (if (counted-transaction
            stats
            (fn []
              (let [l (ensure left)
                    r (ensure right)]
                (when (pos? delay-ms)
                  (Thread/sleep delay-ms))
                (when (and (nil? (:owner l)) (nil? (:owner r)))
                  (alter left (fn [fork]
                                (-> fork
                                    (assoc :owner philosopher)
                                    (update :uses inc))))
                  (alter right (fn [fork]
                                 (-> fork
                                     (assoc :owner philosopher)
                                     (update :uses inc))))
                  true))))
        true
        (do (Thread/sleep 1) (recur))))))

(defn- release-forks [forks philosopher stats]
  (counted-transaction
    stats
    (fn []
      (let [left (nth forks philosopher)
            right (nth forks (mod (inc philosopher) (count forks)))]
        (alter left assoc :owner nil)
        (alter right assoc :owner nil)))))

(defn simulate
  "Run dining philosophers with STM. transaction-delay-ms widens the
   conflict window for a livelock experiment. Requires at least 2 philosophers."
  [{:keys [philosophers rounds think-ms dine-ms transaction-delay-ms]
    :or {philosophers 5 rounds 10 think-ms 1 dine-ms 1
         transaction-delay-ms 0}}]
  (when-not (and (>= philosophers 2) (pos? rounds)
                 (every? #(>= % 0)
                         [think-ms dine-ms transaction-delay-ms]))
    (throw (IllegalArgumentException. "Invalid simulation parameters")))
  (let [forks (vec (repeatedly philosophers
                               #(ref {:uses 0 :owner nil})))
        stats {:transactions (atom 0) :starts (atom 0)}
        gate (java.util.concurrent.CountDownLatch. 1)
        start (System/nanoTime)
        workers (mapv
                  (fn [id]
                    (future
                      (.await gate)
                      (dotimes [_ rounds]
                        (Thread/sleep think-ms)
                        (acquire-forks forks id stats transaction-delay-ms)
                        (Thread/sleep dine-ms)
                        (release-forks forks id stats))))
                  (range philosophers))]
    (.countDown gate)
    (doseq [worker workers] @worker)
    {:milliseconds (/ (- (System/nanoTime) start) 1e6)
     :transactions @(:transactions stats)
     :transaction-starts @(:starts stats)
     :restarts (- @(:starts stats) @(:transactions stats))
     :forks (mapv deref forks)}))

(defn compare-parity
  "Run the same workload with odd and even numbers of philosophers."
  ([] (compare-parity 5))
  ([odd-count]
   (when-not (odd? odd-count)
     (throw (IllegalArgumentException. "odd-count must be odd")))
   {:odd (simulate {:philosophers odd-count
                    :transaction-delay-ms 2})
    :even (simulate {:philosophers (inc odd-count)
                     :transaction-delay-ms 2})}))
