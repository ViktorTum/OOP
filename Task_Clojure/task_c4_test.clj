(ns task-c4-test
  (:require [clojure.test :refer :all]
            [task-c4 :as c4]))

(deftest factory-collects-inputs-and-produces
  (let [output (c4/storage "Product" 0)
        factory (c4/factory 2 0 output "Ore" 3 "Lumber" 2)
        ore (atom 3 :validator #(>= % 0))
        lumber (atom 2 :validator #(>= % 0))
        state @(factory :worker)
        half-ready (c4/notify-msg state "Ore" ore 3)
        ready (c4/notify-msg half-ready "Lumber" lumber 2)]
    (await (output :worker))
    (is (= 0 @ore))
    (is (= 0 @lumber))
    (is (= {"Ore" 0 "Lumber" 0} (:buffer ready)))
    (is (= 2 @(output :storage)))))

(deftest shared-storage-never-goes-negative
  (let [output (c4/storage "Product" 0)
        factory (c4/factory 1 0 output "Ore" 10)
        ore (atom 2 :validator #(>= % 0))
        state @(factory :worker)
        updated (c4/notify-msg state "Ore" ore 2)]
    (is (= 0 @ore))
    (is (= 2 (get-in updated [:buffer "Ore"])))
    (is (nil? (agent-error (factory :worker))))))

(deftest scarce-input-reaches-both-factories
  (let [left-output (c4/storage "Left" 0)
        right-output (c4/storage "Right" 0)
        left (c4/factory 1 0 left-output "Ore" 4)
        right (c4/factory 1 0 right-output "Ore" 4)
        ore (c4/storage "Ore" 0 left right)]
    (dotimes [_ 4]
      (send (ore :worker) c4/supply-msg 2))
    (await (ore :worker))
    (await (left :worker) (right :worker))
    (await (left-output :worker) (right-output :worker))
    (is (= 1 @(left-output :storage)))
    (is (= 1 @(right-output :storage)))
    (is (= 0 @(ore :storage)))))
