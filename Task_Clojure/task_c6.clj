(ns task-c6)

;;;an empty route map
;;;it is enough to use either forward or backward part (they correspond to each other including shared reference to number of tickets)
;;;:forward is a map with route start point names as keys and nested map as values
;;;each nested map has route end point names as keys and route descriptor as values
;;;each route descriptor is a map (structure in fact) of the fixed structure where 
;;;:price contains ticket price
;;;and :tickets contains reference to tickets number
;;;:backward has the same structure but start and end points are reverted 
(def empty-map
  {:forward {},
   :backward {}})

(defn route
  "Add a new route (route) to the given route map
   route-map - route map to modify
   from - name (string) of the start point of the route
   to - name (string) of the end poiunt of the route
   price - ticket price
   tickets-num - number of tickets available"
  [route-map from to price tickets-num]
  (let [tickets (ref tickets-num :validator (fn [state] (>= state 0))),     ;reference for the number of tickets 
        orig-source-desc (or (get-in route-map [:forward from]) {}),
        orig-reverse-dest-desc (or (get-in route-map [:backward to]) {}),
        route-desc {:price price,                                            ;route descriptor
                   :tickets tickets},
        source-desc (assoc orig-source-desc to route-desc),
        reverse-dest-desc (assoc orig-reverse-dest-desc from route-desc)]
    (-> route-map
      (assoc-in [:forward from] source-desc)
      (assoc-in [:backward to] reverse-dest-desc))))

(def transaction-calls (atom 0))
(def transaction-starts (atom 0))

(defn reset-booking-stats! []
  (reset! transaction-calls 0)
  (reset! transaction-starts 0))

(defn booking-stats []
  {:transactions @transaction-calls
   :transaction-starts @transaction-starts
   :restarts (- @transaction-starts @transaction-calls)})

(defn- cheapest-path [route-map from to]
  ;; Each queue entry stores [total-price path current-city].
  (loop [frontier (sorted-set [0 [] from])
         best {from [0 []]}]
    (when-let [[price path city] (first frontier)]
      (let [remaining (disj frontier [price path city])]
        (if (not= [price path] (get best city))
          (recur remaining best)
          (if (= city to)
            {:price price :path path}
            (let [[next-frontier next-best]
                  (reduce-kv
                    (fn [[queue known] destination descriptor]
                      (if (pos? @(:tickets descriptor))
                        (let [candidate [(+ price (:price descriptor))
                                         (conj path destination)]
                              previous (get known destination)]
                          (if (or (nil? previous)
                                  (neg? (compare candidate previous)))
                            [(conj queue (conj candidate destination))
                             (assoc known destination candidate)]
                            [queue known]))
                        [queue known]))
                    [remaining best]
                    (get-in route-map [:forward city] {}))]
              (recur next-frontier next-best))))))))

(defn book-tickets
  "Tries to book tickets and decrement appropriate references in route-map atomically
   returns map with either :price (for the whole route) and :path (a list of destination names) keys 
          or with :error key that indicates that booking is impossible due to lack of tickets"
  [route-map from to]
  (if (= from to)
    {:path '(), :price 0}
    (do
      (swap! transaction-calls inc)
      (dosync
        (swap! transaction-starts inc)
        (if-let [{:keys [price path]} (cheapest-path route-map from to)]
          (do
            (doseq [[source destination]
                    (map vector (cons from path) path)]
              (alter (get-in route-map
                             [:forward source destination :tickets]) dec))
            {:path (apply list path) :price price})
          {:error :unavailable})))))
  
;;;cities
(defn sample-route-map []
  (-> empty-map
             (route "City1" "Capital"    200 5)
             (route "Capital" "City1"    250 5)
             (route "City2" "Capital"    200 5)
             (route "Capital" "City2"    250 5)
             (route "City3" "Capital"    300 3)
             (route "Capital" "City3"    400 3)
             (route "City1" "Town1_X"    50 2)
             (route "Town1_X" "City1"    150 2)
             (route "Town1_X" "TownX_2"  50 2)
             (route "TownX_2" "Town1_X"  150 2)
             (route "Town1_X" "TownX_2"  50 2)
             (route "TownX_2" "City2"    50 3)
             (route "City2" "TownX_2"    150 3)
             (route "City2" "Town2_3"    50 2)
             (route "Town2_3" "City2"    150 2)
             (route "Town2_3" "City3"    50 3)
             (route "City3" "Town2_3"    150 2)))

(def spec1 (sample-route-map))

(defn booking-future
  ([route-map from to init-delay loop-delay]
   (booking-future route-map from to init-delay loop-delay nil))
  ([route-map from to init-delay loop-delay first-round-barrier]
   (future
     (Thread/sleep init-delay)
     (let [first-booking (book-tickets route-map from to)]
       (when first-round-barrier
         (.countDown first-round-barrier)
         (.await first-round-barrier))
       (if (:error first-booking)
         []
         (loop [bookings [first-booking]]
           (Thread/sleep loop-delay)
           (let [booking (book-tickets route-map from to)]
             (if (:error booking)
               bookings
               (recur (conj bookings booking))))))))))

(defn print-bookings [name ft]
  (println (str name ":") (count ft) "bookings")
  (doseq [booking ft]
    (println "price:" (booking :price) "path:" (booking :path) )))

(defn run []
  (reset-booking-stats!)
  (let [routes (sample-route-map)
        first-round-barrier (java.util.concurrent.CountDownLatch. 3)
        f1 (booking-future routes "City1" "City3" 0 1 first-round-barrier)
        f2 (booking-future routes "City1" "City2" 0 1 first-round-barrier)
        f3 (booking-future routes "City2" "City3" 0 1 first-round-barrier)
        bookings {:city1-city3 @f1 :city1-city2 @f2 :city2-city3 @f3}
        stats (booking-stats)]
    (print-bookings "City1->City3" (:city1-city3 bookings))
    (print-bookings "City1->City2" (:city1-city2 bookings))
    (print-bookings "City2->City3" (:city2-city3 bookings))
    (println "Total (re-)starts:" (:transaction-starts stats)
             "restarts:" (:restarts stats))
    {:bookings bookings :stats stats}))
