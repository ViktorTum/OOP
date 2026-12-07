(ns task-c1)

(defn strings-without-neighbours
  "All strings of length n over alphabet, with unequal adjacent characters."
  [alphabet n]
  (when (neg? n)
    (throw (IllegalArgumentException. "n must be non-negative")))
  (reduce (fn [prefixes _]
            (reduce (fn [result prefix]
                      (concat result
                              (map #(str prefix %)
                                   (remove #(.endsWith ^String prefix ^String %)
                                           alphabet))))
                    '() prefixes))
          '("") (range n)))
