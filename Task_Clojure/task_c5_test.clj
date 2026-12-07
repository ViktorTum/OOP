(ns task-c5-test
  (:require [clojure.test :refer :all]
            [task-c5 :refer [simulate]]))

(deftest odd-and-even-finish
  (doseq [n [5 6]]
    (let [rounds 4
          result (simulate {:philosophers n :rounds rounds
                            :think-ms 0 :dine-ms 0})]
      (is (= (* 2 n rounds)
             (reduce + (map :uses (:forks result)))))
      (is (every? #(nil? (:owner %)) (:forks result)))
      (is (<= 0 (:restarts result))))))
