# Devices Notes
## 9/16

### How can we talk to the outside world?
- An Operating System is a low-level software layer between user applications and hardware that controls the inner-workings of a computer; hides many messy details of the access to hardware; provides an abstraction of the hardware by an interface.

### What are our design goals?
- We want our operating system to manage which devices are plugged in.
- We want to be able to use our devices in appropriate ways, depending on what they are.
- We want our devices to be shared between applications and/or users with permissions.
- We want to provide an abstraction layer so that individual apps can use devices easily.

### Abstraction Layer
- We want user programs to be able to work with the devices in our system without having to know details of the hardware
- We do this by providing libraries that provide services.
- We want to provide an abstraction layer so that individual apps can use devices easily.

### Abstraction layers are specific
- Each operating system has their own
- Each device "type" has its own
- This can be very good - applications become easy to write when you don't have to think about the details of digital camera vs scanner, you just say "load an image for me"
- Writing these requires a lot of domain knowledge
- Sometimes devices come along with capabilities/configuration that the layer doesn't support.