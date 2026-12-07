(ns task-c2-test
  (:require [clojure.test :refer :all]
            [task-c2 :refer [primes]]))

(deftest first-primes
  (is (= [2 3 5 7 11 13 17 19 23 29]
         (vec (take 10 primes)))))

(deftest more-primes
  (is (= 541 (nth primes 99)))
  (is (= 7919 (nth primes 999))))
