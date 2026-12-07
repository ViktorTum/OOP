(ns task-c1-test
  (:require [clojure.test :refer :all]
            [task-c1 :refer [strings-without-neighbours]]))

(deftest generated-strings
  (is (= #{"ab" "ac" "ba" "bc" "ca" "cb"}
         (set (strings-without-neighbours ["a" "b" "c"] 2))))
  (is (= [""] (vec (strings-without-neighbours ["a"] 0))))
  (is (empty? (strings-without-neighbours ["a"] 2))))
