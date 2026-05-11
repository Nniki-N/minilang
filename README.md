# minilang

A tree-walking interpreter for a small custom programming language

## Build
`bash./gradlew classes`

## Run
### From the console directly
Run command, type or paste a program and press Ctrl+D

```bash
java -cp build/classes/java/main minilang.Main
```
### Example

```
x = 2
y = (x + 2) * 2
^D
x: 2
y: 8
```

### From a file
Create a file (for example, `prog.ml`) with your program:

```
x = 0
y = 0
while x < 3 do {
    if x == 1 then y = 10
    else y = y + 1
    x = x + 1
}
```
Then run it:

```bash
java -cp build/classes/java/main minilang.Main < prog.ml
```



### Run the tests

```bash
./gradlew test
```

## Language basics

```
# Variables
x = 42
y = (x + 2) * 2
 
# If / else
if x > 10 then y = 100 else y = 0
 
# If / else on multiple lines
if x > 10 then {
    y = 100
    z = 200
} else {
    y = 0
    z = 0
}
 
# While loop
while x < 10 do x = x + 1
 
# While loop with multiple statements 1
while x < 10 do {
    y = y + x
    x = x + 1
}

# While loop with multiple statements 2
while x < 3 do if x == 1 then y = 10 else y = y + 1, x = x + 1
 
# Functions
fun add(a, b) { return a + b }
result = add(2, 3)
 
# Recursive function
fun fact(n) { if n <= 0 then return 1 else return n * fact(n - 1) }
a = fact(5)
```
