(ns task-c6-test
  (:require [clojure.test :refer :all]
            [task-c6 :as c6]))

(deftest cheapest-available-route
  (let [routes (-> c6/empty-map
                   (c6/route "A" "B" 1 1)
                   (c6/route "B" "C" 1 1)
                   (c6/route "A" "C" 5 1))]
    (is (= {:path '("B" "C") :price 2}
           (c6/book-tickets routes "A" "C")))
    (is (= {:path '("C") :price 5}
           (c6/book-tickets routes "A" "C")))
    (is (= {:error :unavailable}
           (c6/book-tickets routes "A" "C")))))

(deftest concurrent-bookings-are-atomic
  (let [routes (-> c6/empty-map
                   (c6/route "A" "B" 1 3)
                   (c6/route "B" "C" 1 3))
        results (mapv deref
                      (doall (repeatedly 20
                                        #(future (c6/book-tickets
                                                   routes "A" "C")))))]
    (is (= 3 (count (remove :error results))))
    (is (= 0 @(get-in routes [:forward "A" "B" :tickets])))
    (is (= 0 @(get-in routes [:forward "B" "C" :tickets])))))

(deftest sample-customers-all-book
  (let [result (c6/run)]
    (is (every? seq (vals (:bookings result))))))
