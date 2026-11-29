
use serde::Serialize;

const STACK_MAX: usize = 256;

pub const OP_CONSTANT: u8 = 0;
pub const OP_ADD: u8 = 1;
pub const OP_SUBTRACT: u8 = 2;
pub const OP_PRINT: u8 = 3;
pub const OP_RETURN: u8 = 4;

#[derive(Serialize)]
pub struct VmResult {
    pub done: bool,
    pub ip: usize,
    pub stack: Vec<f64>,
    pub output: Vec<String>,
    pub trace: Vec<String>,
    pub error: Option<String>,
}

pub struct VM {
    stack: [f64; STACK_MAX],
    stack_top: usize,
    bytecode: Vec<u8>,
    ip: usize,
    done: bool,
    output: Vec<String>,
    trace: Vec<String>,
    error: Option<String>,
}

impl VM {
    pub fn new(bytecode: Vec<u8>) -> Self {
        Self {
            stack: [0.0; STACK_MAX],
            stack_top: 0,
            bytecode,
            ip: 0,
            done: false,
            output: Vec::new(),
            trace: Vec::new(),
            error: None,
        }
    }

    fn push(&mut self, value: f64) -> Result<(), String> {
        if self.stack_top >= STACK_MAX {
            return Err("Stack overflow".into());
        }

        self.stack[self.stack_top] = value;
        self.stack_top += 1;

        Ok(())
    }

    fn pop(&mut self) -> Result<f64, String> {
        if self.stack_top == 0 {
            return Err("Stack underflow".into());
        }

        self.stack_top -= 1;

        Ok(self.stack[self.stack_top])
    }

    fn read_byte(&mut self) -> Result<u8, String> {
        if self.ip >= self.bytecode.len() {
            return Err("Unexpected end of bytecode".into());
        }

        let byte = self.bytecode[self.ip];
        self.ip += 1;

        Ok(byte)
    }

    fn execute_instruction(&mut self) -> Result<(), String> {
        let instruction = self.read_byte()?;

        match instruction {
            OP_CONSTANT => {
                let value = self.read_byte()? as f64;

                self.push(value)?;

                self.trace.push(format!("PUSH {}", value));
            }

            OP_ADD => {
                let b = self.pop()?;
                let a = self.pop()?;

                self.push(a + b)?;

                self.trace.push(format!("ADD: {} + {}", a, b));
            }

            OP_SUBTRACT => {
                let b = self.pop()?;
                let a = self.pop()?;

                self.push(a - b)?;

                self.trace.push(format!(
                    "SUBTRACT: {} - {}", a, b
                ));
            }

            OP_PRINT => {
                let value = self.pop()?;

                self.output.push(value.to_string());

                self.trace.push(format!("PRINT {}", value));
            }

            OP_RETURN => {
                self.trace.push("RETURN".into());
                self.done = true;
            }

            _ => {
                return Err(format!(
                    "Unknown opcode: {}", instruction
                ));
            }
        }

        Ok(())
    }

    pub fn step(&mut self) {
        if self.done || self.error.is_some() {
            return;
        }

        if let Err(error) = self.execute_instruction() {
            self.error = Some(error);
            self.done = true;
        }
    }

    pub fn run_steps(&mut self, count: usize) {
        for _ in 0..count {
            if self.done {
                break;
            }

            self.step();
        }
    }

    pub fn run_all(&mut self) {
        while !self.done {
            self.step();
        }
    }

    pub fn result(&self) -> VmResult {
        VmResult {
            done: self.done,
            ip: self.ip,
            stack: self.stack[..self.stack_top].to_vec(),
            output: self.output.clone(),
            trace: self.trace.clone(),
            error: self.error.clone(),
        }
    }
}

pub fn execute(
    bytecode: Vec<u8>,
    steps: Option<usize>,
) -> VmResult {
    let mut vm = VM::new(bytecode);

    match steps {
        Some(count) => vm.run_steps(count),
        None => vm.run_all(),
    }

    vm.result()
}

// Android JNI bridge

#[no_mangle]
pub extern "system" fn Java_com_example_rustvm_VmBridge_nativeExecute<'local>(
    mut env: jni::JNIEnv<'local>,
    _class: jni::objects::JClass<'local>,
    bytecode: jni::objects::JByteArray<'local>,
    max_steps: jni::sys::jint,
) -> jni::objects::JString<'local> {

    let result = (|| -> Result<String, String> {
        let bytes = env
            .convert_byte_array(&bytecode)
            .map_err(|e| e.to_string())?;

        if max_steps < -1 {
            return Err("Invalid step count".into());
        }

        let steps = if max_steps == -1 {
            None
        } else {
            Some(max_steps as usize)
        };

        let result = execute(bytes, steps);

        serde_json::to_string(&result)
            .map_err(|e| e.to_string())
    })();

    let json = match result {
        Ok(value) => value,

        Err(error) => serde_json::json!({
            "done": true,
            "ip": 0,
            "stack": [],
            "output": [],
            "trace": [],
            "error": error
        }).to_string(),
    };

    env.new_string(json)
        .unwrap_or_else(|_| {
            env.new_string("{}")
                .expect("Could not create JNI string")
        })
}

// Unit tests

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn test_addition() {
        let code = vec![
            OP_CONSTANT, 10,
            OP_CONSTANT, 20,
            OP_ADD,
            OP_PRINT,
            OP_RETURN,
        ];

        let result = execute(code, None);

        assert_eq!(result.output, vec!["30"]);
        assert!(result.done);
    }

    #[test]
    fn test_subtraction() {
        let code = vec![
            OP_CONSTANT, 30,
            OP_CONSTANT, 5,
            OP_SUBTRACT,
            OP_PRINT,
            OP_RETURN,
        ];

        let result = execute(code, None);

        assert_eq!(result.output, vec!["25"]);
    }

    #[test]
    fn test_step_execution() {
        let code = vec![
            OP_CONSTANT, 10,
            OP_CONSTANT, 20,
            OP_ADD,
            OP_RETURN,
        ];

        let result = execute(code, Some(2));

        assert_eq!(result.stack, vec![10.0, 20.0]);
        assert_eq!(result.ip, 4);
        assert!(!result.done);
    }

    #[test]
    fn test_stack_underflow() {
        let result = execute(vec![OP_ADD], None);

        assert_eq!(
            result.error.as_deref(),
            Some("Stack underflow")
        );
    }

    #[test]
    fn test_unknown_opcode() {
        let result = execute(vec![99], None);

        assert!(result.error.is_some());
    }
}
