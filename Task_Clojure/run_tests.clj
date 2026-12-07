(require '[clojure.test :as test])
(require 'task-c1-test 'task-c2-test 'task-c3-test
         'task-c4-test 'task-c5-test 'task-c6-test)

(let [result (test/run-tests 'task-c1-test 'task-c2-test 'task-c3-test
                             'task-c4-test 'task-c5-test 'task-c6-test)]
  (shutdown-agents)
  (when (pos? (+ (:fail result) (:error result)))
    (System/exit 1)))
