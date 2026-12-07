(ns task-c3-test
  (:require [clojure.test :refer :all]
            [task-c3 :refer [parallel-filter]]))

(deftest matches-filter
  (is (= (filter odd? (range 1000))
         (parallel-filter odd? (range 1000) 17 4)))
  (is (empty? (parallel-filter odd? [] 4 2)))
  (is (empty? (parallel-filter (constantly false) (range 100) 4 2))))

(deftest infinite-input-and-order
  (is (= [0 3 6 9 12 15 18 21 24 27]
         (vec (take 10 (parallel-filter #(zero? (mod % 3))
                                        (range) 4 3))))))

(deftest validates-parameters
  (is (thrown? IllegalArgumentException
               (parallel-filter odd? (range 10) 0 2))))
