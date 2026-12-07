(ns task-c3)

(defn parallel-filter
  "Lazy parallel filter. At most parallelism blocks are submitted per batch."
  ([pred coll]
   (parallel-filter pred coll 256
                    (.availableProcessors (Runtime/getRuntime))))
  ([pred coll block-size parallelism]
   (when-not (and (pos? block-size) (pos? parallelism))
     (throw (IllegalArgumentException.
             "block-size and parallelism must be positive")))
   (->> coll
        (partition-all block-size)
        (map #(future (doall (filter pred %))))
        (partition-all parallelism)
        (mapcat doall)
        (mapcat deref))))

(defn benchmark
  "Compare sequential and parallel filtering of the same finite input."
  ([] (benchmark 200 10))
  ([n delay-ms]
   (let [data (range n)
         pred (fn [x] (Thread/sleep delay-ms) (even? x))
         timed (fn [f]
                 (let [start (System/nanoTime)
                       result (doall (f pred data))]
                   {:milliseconds (/ (- (System/nanoTime) start) 1e6)
                    :count (count result)}))]
     {:sequential (timed filter)
      :parallel (timed #(parallel-filter %1 %2 10 8))})))
