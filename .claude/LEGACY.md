# 레거시 코드 분석 보고서

> **작성일**: 2026-02-08
> **목적**: 현재 코드베이스의 일관성 없는 패턴과 기술 부채를 문서화하여 개선 방향을 수립

---

## 📌 개요

이 문서는 현재 프로젝트를 **레거시 코드**로 정의하고, 개선이 필요한 비일관적인 패턴과 규칙이 명확하지 않은 부분을 정리합니다.

### 레거시 코드의 특징
- ✅ 동작하는 코드이지만 일관성이 부족
- ✅ 명확한 규칙 없이 여러 패턴이 혼재
- ✅ 리팩토링 및 표준화가 필요한 상태
- ✅ 새로운 개발자가 패턴을 예측하기 어려움

---

## 🔴 심각도 분류

| 심각도 | 설명 | 영향 |
|--------|------|------|
| **높음** | 시스템 안정성이나 확장성에 직접적인 영향 | 우선적으로 개선 필요 |
| **중간** | 코드 일관성과 유지보수성에 영향 | 점진적 개선 필요 |
| **낮음** | 코드 품질에 영향, 기능에는 문제 없음 | 여유가 있을 때 개선 |

---

## 1️⃣ 서비스 계층 어노테이션 비일관성

### 심각도: 🟡 중간

### 문제점
비즈니스 로직을 처리하는 클래스에 `@Service`와 `@Component`가 혼용되어 사용되고 있습니다.

### 사례

#### ❌ `@Component` 사용 (비일관적)
```kotlin
// core/core-api/src/main/kotlin/io/dodn/commerce/core/domain/PointService.kt:10
@Component
class PointService(...)

// core/core-api/src/main/kotlin/io/dodn/commerce/core/domain/ReviewFinder.kt:9
@Component
class ReviewFinder(...)

// core/core-api/src/main/kotlin/io/dodn/commerce/core/domain/ProductFinder.kt:14
@Component
class ProductFinder(...)

// core/core-api/src/main/kotlin/io/dodn/commerce/core/domain/PointHandler.kt:13
@Component
class PointHandler(...)

// core/core-api/src/main/kotlin/io/dodn/commerce/core/domain/ReviewManager.kt:10
@Component
class ReviewManager(...)
```

#### ✅ `@Service` 사용 (권장 패턴)
```kotlin
@Service
class OrderService(...)

@Service
class CartService(...)

@Service
class PaymentService(...)
```

### 영향
- **의미적 불명확성**: `@Component`는 범용 빈이고, `@Service`는 비즈니스 로직 계층을 명시적으로 표현
- **계층 파악 어려움**: 새로운 개발자가 어떤 클래스가 서비스인지 구분하기 어려움
- **일관되지 않은 코드베이스**: 동일한 역할의 클래스가 다른 어노테이션 사용

### 개선 방향
```kotlin
// 원칙: 비즈니스 로직을 처리하는 모든 클래스는 @Service 사용
@Service  // @Component 대신
class PointService(...)

@Service
class ReviewFinder(...)
```

---

## 2️⃣ 혼재된 아키텍처 패턴: Service vs Finder/Manager/Handler

### 심각도: 🔴 높음

### 문제점
비즈니스 로직이 `Service` 클래스와 `Finder`, `Manager`, `Handler` 등의 헬퍼 클래스로 분산되어 있으며, 명확한 분리 기준이 없습니다.

### 사례

#### 패턴 1: Service + Finder/Manager 분리
```kotlin
// core/core-api/src/main/kotlin/io/dodn/commerce/core/domain/ReviewService.kt:9-12
@Service
class ReviewService(
    private val reviewFinder: ReviewFinder,        // 조회 로직 위임
    private val reviewManager: ReviewManager,      // 변경 로직 위임
    private val reviewPolicyValidator: ReviewPolicyValidator,  // 검증 위임
) {
    fun getReviews(...) = reviewFinder.getReviews(...)
    fun createReview(...) = reviewManager.create(...)
}

// core/core-api/src/main/kotlin/io/dodn/commerce/core/domain/ProductService.kt:8-9
@Service
class ProductService(
    private val productFinder: ProductFinder,  // 조회 로직 위임
) {
    fun getProducts(...) = productFinder.getProducts(...)
}

// core/core-api/src/main/kotlin/io/dodn/commerce/core/domain/PointService.kt:9-12
@Component
class PointService(
    private val pointHandler: PointHandler,  // 거의 모든 로직 위임
) {
    // 얇은 래퍼 역할만 수행
}
```

#### 패턴 2: Service가 직접 처리
```kotlin
// core/core-api/src/main/kotlin/io/dodn/commerce/core/domain/CartService.kt
@Service
class CartService(
    private val cartItemRepository: CartItemRepository,
    private val productRepository: ProductRepository,
) {
    // 헬퍼 없이 직접 비즈니스 로직 처리
    fun getCart(user: User): Cart { ... }

    @Transactional
    fun addCartItem(user: User, item: AddCartItem): Long { ... }
}
```

### 영향
- **책임 분산의 불명확성**: 언제 헬퍼를 만들고, 언제 Service에 직접 작성해야 하는지 기준이 없음
- **추상화 수준 불일치**: `PointService`는 얇은 래퍼, `CartService`는 직접 처리
- **예측 불가능한 구조**: 새 기능 개발 시 어떤 패턴을 따라야 할지 혼란
- **과도한 분산**: 로직이 여러 클래스에 흩어져 추적이 어려움

### 개선 방향
```kotlin
// 옵션 1: Service에 모든 로직 통합 (단순한 경우)
@Service
class ReviewService(...) {
    fun getReviews(...): List<Review> { /* 직접 처리 */ }
    fun createReview(...): Long { /* 직접 처리 */ }
}

// 옵션 2: 복잡한 경우에만 명확한 기준으로 분리
// - Finder: 복잡한 조회 로직 (여러 테이블 조인, 복잡한 변환)
// - Validator: 도메인 정책 검증 (재사용 가능한 규칙)
// - Manager: 특정 도메인 객체의 생명주기 관리

// 기준: 클래스가 100줄 이상이거나, 명확히 분리 가능한 책임이 있을 때만 분리
```

---

## 3️⃣ 리포지토리 메서드 명명 비일관성

### 심각도: 🟡 중간

### 문제점
Spring Data JPA 리포지토리 메서드의 명명 규칙이 일관되지 않습니다.

### 사례

#### 문제 1: 동일 이름의 메서드 오버로딩 (타입만 다름)
```kotlin
// storage/db-core/src/main/kotlin/io/dodn/commerce/storage/db/core/CancelRepository.kt:9-11
interface CancelRepository : JpaRepository<CancelEntity, Long> {
    // 같은 이름, 다른 반환 타입 - Kotlin에서는 가능하지만 혼란스러움
    fun findAllByCanceledAtBetween(from: LocalDateTime, to: LocalDateTime): List<CancelEntity>
    fun findAllByCanceledAtBetween(from: LocalDateTime, to: LocalDateTime, pageable: Pageable): Slice<CancelEntity>
}
```

#### 문제 2: 혼재된 명명 패턴
```kotlin
// storage/db-core/src/main/kotlin/io/dodn/commerce/storage/db/core/PaymentRepository.kt:9-11
interface PaymentRepository : JpaRepository<PaymentEntity, Long> {
    fun findByOrderId(orderId: Long): PaymentEntity?  // 단수
    fun findAllByStateAndPaidAtBetween(...): List<PaymentEntity>  // 복수
}

// storage/db-core/src/main/kotlin/io/dodn/commerce/storage/db/core/ProductRepository.kt:7
fun findByIdIn(productIds: List<Long>): List<ProductEntity>  // In 패턴

// storage/db-core/src/main/kotlin/io/dodn/commerce/storage/db/core/ReviewRepository.kt:10-13
interface ReviewRepository : JpaRepository<ReviewEntity, Long> {
    fun findByTargetTypeAndTargetIdInAndStatusOrderByIdDesc(
        targetType: ReviewTargetType,
        targetId: List<Long>,
        status: EntityStatus,
    ): List<ReviewEntity>  // 긴 메서드명
}
```

#### 문제 3: Pageable 처리 비일관성
```kotlin
// 어떤 리포지토리는 List 반환
fun findAllByStatus(status: EntityStatus): List<Entity>

// 어떤 리포지토리는 Slice 반환
fun findAllByStatus(status: EntityStatus, pageable: Pageable): Slice<Entity>

// 일관된 페이징 전략 부재
```

### 영향
- **API 예측 불가**: 메서드명만으로 반환 타입을 예측할 수 없음
- **페이징 불일치**: 어떤 조회가 페이징을 지원하는지 명확하지 않음
- **메서드 발견 어려움**: 비슷한 메서드가 여러 형태로 존재

### 개선 방향
```kotlin
// 명확한 명명 규칙 수립
interface CancelRepository : JpaRepository<CancelEntity, Long> {
    // 전체 조회
    fun findAllByCanceledAtBetween(from: LocalDateTime, to: LocalDateTime): List<CancelEntity>

    // 페이징 조회 - 메서드명에 명확히 구분
    fun findSliceByCanceledAtBetween(from: LocalDateTime, to: LocalDateTime, pageable: Pageable): Slice<CancelEntity>
}

// 또는 Page 반환으로 통일
fun findPageByCanceledAtBetween(..., pageable: Pageable): Page<CancelEntity>
```

---

## 4️⃣ DTO 변환 패턴의 비일관성

### 심각도: 🟡 중간

### 문제점
Request DTO는 멤버 함수(`to*()`)를 사용하고, Response DTO는 companion object(`of()`)를 사용하는 등 변환 패턴이 일관되지 않습니다.

### 사례

#### 패턴 1: Response DTO - Companion Object 사용
```kotlin
// core/core-api/src/main/kotlin/io/dodn/commerce/core/api/controller/v1/response/OrderResponse.kt:14-34
data class OrderResponse(...) {
    companion object {
        fun of(order: Order): OrderResponse { ... }  // 단일 객체 변환
    }
}

// core/core-api/src/main/kotlin/io/dodn/commerce/core/api/controller/v1/response/ReviewResponse.kt:14-27
data class ReviewResponse(...) {
    companion object {
        fun of(review: Review): ReviewResponse { ... }  // 단일
        fun of(reviews: List<Review>): List<ReviewResponse> { ... }  // 리스트 - 오버로딩
    }
}

// core/core-api/src/main/kotlin/io/dodn/commerce/core/api/controller/v1/response/ProductResponse.kt:15-29
data class ProductResponse(...) {
    companion object {
        fun of(products: List<Product>): List<ProductResponse> { ... }  // 리스트만
    }
}

// core/core-api/src/main/kotlin/io/dodn/commerce/core/api/controller/v1/response/CouponResponse.kt:15-27
data class CouponResponse(...) {
    companion object {
        fun of(coupon: Coupon): CouponResponse { ... }
        fun of(coupons: List<Coupon>): List<CouponResponse> { ... }
    }
}
```

#### 패턴 2: Request DTO - 멤버 함수 사용
```kotlin
// core/core-api/src/main/kotlin/io/dodn/commerce/core/api/controller/v1/request/AddCartItemRequest.kt:11-14
data class AddCartItemRequest(
    val productId: Long,
    val quantity: Int,
) {
    fun toAddCartItem() = AddCartItem(...)  // 멤버 함수
}

// core/core-api/src/main/kotlin/io/dodn/commerce/core/api/controller/v1/request/CreateOrderRequest.kt:13-19
data class CreateOrderRequest(...) {
    fun toNewOrder(user: User) = NewOrder(...)  // 파라미터 받는 멤버 함수
}

// core/core-api/src/main/kotlin/io/dodn/commerce/core/api/controller/v1/request/CreatePaymentRequest.kt:13-20
data class CreatePaymentRequest(...) {
    fun toPaymentDiscount() = PaymentDiscount(...)
}

// core/core-api/src/main/kotlin/io/dodn/commerce/core/api/controller/v1/request/CancelRequest.kt:8-10
data class CancelRequest(...) {
    fun toCancelAction() = CancelAction(...)
}
```

### 영향
- **혼란스러운 변환 API**: 어떤 DTO는 `of()`, 어떤 DTO는 `to*()`
- **컨벤션 부재**: 단일/리스트 변환을 어떻게 처리할지 기준이 없음
- **일부 Response는 `of()` 단일만, 일부는 오버로딩**: 예측 불가

### 개선 방향
```kotlin
// 옵션 1: 모두 companion object로 통일
data class AddCartItemRequest(...) {
    companion object {
        fun toDomain(request: AddCartItemRequest): AddCartItem = ...
    }
}

// 옵션 2: 모두 멤버 함수로 통일
data class OrderResponse(...) {
    fun fromDomain(order: Order): OrderResponse = ...
}

// 옵션 3: 명확한 규칙 정의 (권장)
// Request → Domain: 멤버 함수 to*() 사용
// Domain → Response: companion object of() 사용
// 단, of()는 단일 객체만 처리하고 리스트는 map 사용

// Controller에서:
val response = requests.map { OrderResponse.of(it) }  // 명시적 변환
```

---

## 5️⃣ 트랜잭션 관리 비일관성

### 심각도: 🔴 높음

### 문제점
- Spring의 `@Transactional`과 Jakarta의 `@Transactional`이 혼용
- 일부 변경 메서드에 트랜잭션이 누락

### 사례

#### 혼재된 Import
```kotlin
// Spring 트랜잭션 사용 (권장)
import org.springframework.transaction.annotation.Transactional

@Service
class CartService(...) {
    @Transactional
    fun addCartItem(...) { ... }
}

// Jakarta 트랜잭션 사용 (비일관적)
import jakarta.transaction.Transactional

// core/core-api/src/main/kotlin/io/dodn/commerce/core/domain/ReviewManager.kt:7
@Component
class ReviewManager(...) {
    @Transactional  // jakarta.transaction.Transactional
    fun create(...) { ... }
}

// core/core-api/src/main/kotlin/io/dodn/commerce/core/domain/QnAService.kt:11
@Service
class QnAService(...) {
    @Transactional  // jakarta.transaction.Transactional
    fun createQuestion(...) { ... }
}

// core/core-api/src/main/kotlin/io/dodn/commerce/core/domain/FavoriteService.kt:10
@Service
class FavoriteService(...) {
    @Transactional  // jakarta.transaction.Transactional
    fun register(...) { ... }
}
```

#### 트랜잭션 누락
```kotlin
// core/core-api/src/main/kotlin/io/dodn/commerce/core/domain/PaymentService.kt:96
fun fail(paymentId: Long) {
    // @Transactional 없음!
    val payment = paymentRepository.findByIdOrNull(paymentId) ?: return
    payment.fail()  // 상태 변경이지만 트랜잭션 없음
}
```

#### 불명확한 트랜잭션 경계
```kotlin
// core/core-api/src/main/kotlin/io/dodn/commerce/core/domain/SettlementService.kt
@Service
class SettlementService(...) {
    @Transactional
    fun calculate(...) { ... }  // 트랜잭션 있음

    fun loadTargets(...) {  // 트랜잭션 없음, but 내부에서 여러 조회
        try {
            // 배치 처리
        } catch (e: Exception) {
            // 에러 무시
        }
    }

    fun transfer(...) {  // 트랜잭션 없음, but 내부에서 여러 변경
        try {
            // 배치 처리
        } catch (e: Exception) {
            // 에러 무시
        }
    }
}
```

### 영향
- **데이터 일관성 위험**: 트랜잭션 누락 시 부분 실패 가능
- **동작 불일치**: Spring과 Jakarta 트랜잭션은 세부 동작이 다를 수 있음
- **롤백 실패**: 트랜잭션이 없으면 예외 발생 시 롤백되지 않음
- **동시성 문제**: 트랜잭션 경계가 불명확하면 동시성 이슈 발생 가능

### 개선 방향
```kotlin
// 통일된 트랜잭션 어노테이션 사용
import org.springframework.transaction.annotation.Transactional

@Service
class PaymentService(...) {
    @Transactional  // 모든 변경 메서드에 명시
    fun fail(paymentId: Long) {
        val payment = paymentRepository.findByIdOrNull(paymentId)
            ?: throw CoreException(ErrorType.NOT_FOUND_DATA)
        payment.fail()
    }
}

// 읽기 전용 트랜잭션 명시
@Transactional(readOnly = true)
fun getOrders(userId: Long): List<Order> { ... }

// 배치 처리도 명확한 트랜잭션 경계
@Transactional
fun processBatch(items: List<Item>) {
    items.forEach { processItem(it) }
}
```

---

## 6️⃣ 예외 처리 비일관성

### 심각도: 🔴 높음

### 문제점
도메인 예외, 표준 예외, 커스텀 예외가 혼재되어 일관된 에러 처리가 어렵습니다.

### 사례

#### 패턴 1: CoreException (표준 패턴)
```kotlin
// core/core-api/src/main/kotlin/io/dodn/commerce/core/domain/CartService.kt:63
throw CoreException(ErrorType.NOT_FOUND_DATA)

// Elvis 연산자와 함께
val entity = repository.findById(id)
    ?: throw CoreException(ErrorType.NOT_FOUND_DATA)
```

#### 패턴 2: IllegalStateException
```kotlin
// core/core-api/src/main/kotlin/io/dodn/commerce/core/domain/SettlementTargetLoader.kt:34
val merchant = merchantMap[item.productId]
    ?: throw IllegalStateException("상품 ${item.productId} 의 가맹점 매핑이 존재하지 않음")

// 같은 파일:36
?: throw IllegalStateException("상품 ${item.productId} 의 배송비 설정이 존재하지 않음")
```

#### 패턴 3: UnsupportedOperationException
```kotlin
// core/core-api/src/main/kotlin/io/dodn/commerce/core/domain/SettlementTargetLoader.kt:45
else -> throw UnsupportedOperationException()
```

#### 패턴 4: 예외 없이 early return
```kotlin
// core/core-api/src/main/kotlin/io/dodn/commerce/core/domain/PaymentService.kt:96
fun fail(paymentId: Long) {
    val payment = paymentRepository.findByIdOrNull(paymentId) ?: return  // 예외 없이 리턴
    payment.fail()
}
```

#### 패턴 5: 복잡한 조건 체크
```kotlin
// core/core-api/src/main/kotlin/io/dodn/commerce/core/domain/ProductFinder.kt:41-42
val found = productRepository.findByIdOrNull(productId)?.takeIf { it.isActive() }
    ?: throw CoreException(ErrorType.NOT_FOUND_DATA)

// core/core-api/src/main/kotlin/io/dodn/commerce/core/domain/QnAService.kt:62
val found = productRepository.findByIdOrNull(productId)?.takeIf { it.isActive() }
```

### 영향
- **에러 추적 어려움**: 각 예외 타입마다 다른 핸들링 필요
- **클라이언트 응답 불일치**: `IllegalStateException`은 500 에러, `CoreException`은 정의된 에러 코드
- **예외 vs early return**: 어떤 경우에 예외를 던지고, 어떤 경우에 null을 반환할지 기준 없음
- **비즈니스 예외 vs 시스템 예외**: 구분이 명확하지 않음

### 개선 방향
```kotlin
// 명확한 예외 처리 전략 수립

// 1. 비즈니스 예외는 항상 CoreException 사용
throw CoreException(ErrorType.NOT_FOUND_DATA)
throw CoreException(ErrorType.INVALID_REQUEST)

// 2. 시스템 오류는 IllegalStateException (운영 중 발생하면 안 되는 오류)
?: throw IllegalStateException("설정 오류: 필수 매핑 데이터 누락")

// 3. 구현 불가는 UnsupportedOperationException (명확한 메시지)
else -> throw UnsupportedOperationException("지원하지 않는 결제 타입: $type")

// 4. Early return 제거, 명시적 예외 사용
fun fail(paymentId: Long) {
    val payment = paymentRepository.findByIdOrNull(paymentId)
        ?: throw CoreException(ErrorType.NOT_FOUND_DATA)  // 명시적
    payment.fail()
}

// 5. 복잡한 체크는 명확하게
val product = productRepository.findByIdOrNull(productId)
    ?: throw CoreException(ErrorType.NOT_FOUND_DATA)

if (!product.isActive()) {
    throw CoreException(ErrorType.INACTIVE_PRODUCT)
}
```

---

## 7️⃣ API 응답 패턴 비일관성

### 심각도: 🟡 중간

### 문제점
컨트롤러 응답이 타입 있는 `ApiResponse<T>`와 타입 없는 `ApiResponse<Any>`가 혼용됩니다.

### 사례

#### 타입 있는 응답
```kotlin
// core/core-api/src/main/kotlin/io/dodn/commerce/core/api/controller/v1/OrderController.kt:38-42
@PostMapping("/v1/orders")
fun createOrder(...): ApiResponse<CreateOrderResponse> {
    val key = orderService.createOrder(...)
    return ApiResponse.success(CreateOrderResponse(orderKey = key))
}

// 타입 명시
ApiResponse<List<OrderListResponse>>
ApiResponse<PageResponse<ProductResponse>>
```

#### 타입 없는 응답
```kotlin
// core/core-api/src/main/kotlin/io/dodn/commerce/core/api/controller/v1/CartController.kt:31
@PostMapping("/v1/cart/items")
fun addCartItem(...): ApiResponse<Any> {  // Any 사용
    cartService.addCartItem(...)
    return ApiResponse.success()  // 데이터 없음
}

// core/core-api/src/main/kotlin/io/dodn/commerce/core/api/controller/batch/SettlementBatchController.kt:26
@PostMapping("/batch/settlement/calculate")
fun calculate(): ApiResponse<Any> {  // Any 사용
    settlementService.calculate()
    return ApiResponse.success()
}
```

#### 페이징 응답 비일관성
```kotlin
// 어떤 API는 List 반환
fun getOrders(...): ApiResponse<List<OrderListResponse>>

// 어떤 API는 PageResponse 래퍼 사용
fun getProducts(...): ApiResponse<PageResponse<ProductResponse>>

// 페이징 메타데이터 포함 여부가 일관되지 않음
```

### 영향
- **타입 안정성 저하**: `ApiResponse<Any>`는 컴파일 타임 타입 체크 불가
- **API 문서화 어려움**: 응답 스키마를 자동 생성할 수 없음
- **클라이언트 혼란**: 어떤 API가 데이터를 반환하는지 예측 어려움

### 개선 방향
```kotlin
// 데이터 없는 응답은 Unit 또는 EmptyResponse 사용
fun addCartItem(...): ApiResponse<Unit> {
    cartService.addCartItem(...)
    return ApiResponse.success(Unit)
}

// 또는 명시적 EmptyResponse
data class EmptyResponse(val message: String = "success")

fun addCartItem(...): ApiResponse<EmptyResponse> {
    cartService.addCartItem(...)
    return ApiResponse.success(EmptyResponse())
}

// 페이징은 일관된 래퍼 사용
fun getOrders(...): ApiResponse<PageResponse<OrderListResponse>> {
    val orders = orderService.getOrders(...)
    return ApiResponse.success(PageResponse.of(orders, page))
}
```

---

## 8️⃣ 도메인 모델 vs 엔티티 사용 비일관성

### 심각도: 🔴 높음

### 문제점
서비스 계층에서 도메인 모델과 엔티티의 사용이 일관되지 않습니다.

### 사례

#### 패턴 1: 도메인 모델 사용 (권장)
```kotlin
// core/core-api/src/main/kotlin/io/dodn/commerce/core/domain/CartService.kt:17-44
fun getCart(user: User): Cart {  // 도메인 모델 반환
    val items = cartItemRepository.findByUserIdAndStatus(...)
    return Cart(  // 엔티티 → 도메인 변환
        userId = user.id,
        items = items.map { CartItem(...) }
    )
}

// core/core-api/src/main/kotlin/io/dodn/commerce/core/domain/OrderService.kt:76-103
fun getOrder(user: User, orderKey: String): Order {  // 도메인 모델
    val order = orderRepository.findByOrderKeyAndUserId(...)
    return Order(...)  // 엔티티 → 도메인
}

// core/core-api/src/main/kotlin/io/dodn/commerce/core/domain/QnAService.kt:19-45
fun getQuestions(...): List<Question> {  // 도메인 모델
    val questions = questionRepository.findAll(...)
    return questions.map { Question(...) }
}
```

#### 패턴 2: 엔티티 직접 사용
```kotlin
// core/core-api/src/main/kotlin/io/dodn/commerce/core/domain/PaymentService.kt:31-51
@Transactional
fun create(...): CreatePayment {
    // 엔티티를 직접 조작
    val payment = paymentRepository.save(PaymentEntity(...))
    val payment = paymentRepository.findByIdOrNull(paymentId)
    payment.success()  // 엔티티 메서드 직접 호출
}
```

### 영향
- **계층 경계 불명확**: 엔티티가 서비스 계층까지 노출되면 JPA 의존성이 비즈니스 로직에 침투
- **테스트 어려움**: 엔티티는 JPA 컨텍스트에 의존적, 도메인 모델은 순수 객체
- **변경 영향 범위**: 테이블 구조 변경 시 서비스 로직까지 수정 필요
- **비즈니스 로직 위치**: 엔티티 vs 도메인 모델, 어디에 로직을 작성할지 혼란

### 개선 방향
```kotlin
// 명확한 계층 분리

// 1. Entity는 storage 모듈에만 존재
@Entity
class CartItemEntity(...) : BaseEntity() {
    // 최소한의 상태 변경 메서드만
    fun applyQuantity(quantity: Int) {
        this.quantity = quantity
    }
}

// 2. Domain Model은 core-api 모듈에 존재
data class CartItem(
    val id: Long,
    val product: Product,
    val quantity: Int,
) {
    // 비즈니스 로직
    fun calculateTotalPrice(): Long = product.price.salesPrice * quantity
}

// 3. Service는 Domain Model로 작업
@Service
class CartService(...) {
    fun getCart(user: User): Cart {  // Domain 반환
        val entities = cartItemRepository.findByUserIdAndStatus(...)
        return toDomain(entities)  // 변환 로직
    }

    @Transactional
    fun addCartItem(user: User, item: AddCartItem): Long {
        // Domain → Entity 변환은 Service에서 처리
        val entity = CartItemEntity(...)
        return cartItemRepository.save(entity).id
    }
}
```

---

## 9️⃣ 엔티티 설계 비일관성

### 심각도: 🟡 중간

### 문제점
JPA 엔티티의 설계 방식이 일관되지 않습니다.

### 사례

#### 낙관적 잠금 사용 비일관성
```kotlin
// 사용하는 엔티티
// storage/db-core/src/main/kotlin/io/dodn/commerce/storage/db/core/PointBalanceEntity.kt:13
@Version
private var version: Long? = null

// storage/db-core/src/main/kotlin/io/dodn/commerce/storage/db/core/OwnedCouponEntity.kt:22
@Version
private var version: Long? = null

// 사용하지 않는 엔티티들
class CartItemEntity(...) : BaseEntity()  // @Version 없음
class OrderEntity(...) : BaseEntity()  // @Version 없음
class PaymentEntity(...) : BaseEntity()  // @Version 없음
```

#### 복잡한 생성자
```kotlin
// storage/db-core/src/main/kotlin/io/dodn/commerce/storage/db/core/PaymentEntity.kt:20-32
@Entity
class PaymentEntity(
    val orderId: Long,
    val state: PaymentState,
    val orderKey: String,
    val method: PaymentMethod,
    val amount: Long,
    var paidAt: LocalDateTime? = null,  // 선택적 파라미터
    var successedAt: LocalDateTime? = null,
    var failedAt: LocalDateTime? = null,
) : BaseEntity() {
    // 너무 많은 선택적 파라미터
}
```

#### 엔티티 내 비즈니스 로직
```kotlin
// storage/db-core/src/main/kotlin/io/dodn/commerce/storage/db/core/CartItemEntity.kt:16-18
fun applyQuantity(quantity: Int) {
    this.quantity = max(1, this.quantity + quantity)  // 최소값 1 제약
}

// 비즈니스 규칙이 엔티티에 들어있음 - 도메인 계층에 있어야 함
```

### 영향
- **동시성 제어 불일치**: 일부만 낙관적 잠금 사용, 동시 수정 시 데이터 정합성 문제 가능
- **복잡한 생성자**: 엔티티 생성 시 실수 가능성 증가
- **테스트 어려움**: 복잡한 생성자는 테스트 데이터 준비가 어려움
- **책임 불명확**: 비즈니스 로직이 엔티티에 있으면 재사용과 테스트가 어려움

### 개선 방향
```kotlin
// 1. 낙관적 잠금 명확히 정의
// 동시 수정 가능성이 있는 엔티티만 @Version 사용
@Entity
class PointBalanceEntity(...) {
    @Version
    private var version: Long? = null  // 포인트 잔액은 동시성 제어 필요
}

// 2. 생성자 단순화, 팩토리 메서드 사용
@Entity
class PaymentEntity private constructor(...) {
    companion object {
        fun create(orderId: Long, method: PaymentMethod, amount: Long): PaymentEntity {
            return PaymentEntity(
                orderId = orderId,
                state = PaymentState.PENDING,
                method = method,
                amount = amount,
                // 기본값들
            )
        }
    }
}

// 3. 비즈니스 로직은 도메인 모델로 이동
@Entity
class CartItemEntity(...) {
    // 단순 setter만
    fun updateQuantity(quantity: Int) {
        this.quantity = quantity
    }
}

// 비즈니스 로직은 Service나 Domain Model에서
fun addToCart(item: CartItem, additionalQuantity: Int): CartItem {
    val newQuantity = max(1, item.quantity + additionalQuantity)  // 비즈니스 규칙
    return item.copy(quantity = newQuantity)
}
```

---

## 🔟 쿼리 메서드 패턴 비일관성

### 심각도: 🟡 중간

### 문제점
복잡한 쿼리를 처리하는 방식이 혼재되어 있습니다.

### 사례

#### Spring Data 메서드 네이밍
```kotlin
// storage/db-core/src/main/kotlin/io/dodn/commerce/storage/db/core/CartItemRepository.kt:6-10
interface CartItemRepository : JpaRepository<CartItemEntity, Long> {
    fun findByUserIdAndStatus(userId: Long, status: EntityStatus): List<CartItemEntity>
    fun findByUserIdAndProductId(userId: Long, productId: Long): CartItemEntity?
}
```

#### @Query 어노테이션 사용
```kotlin
// storage/db-core/src/main/kotlin/io/dodn/commerce/storage/db/core/CouponRepository.kt:12-36
@Query(
    """
    SELECT c
    FROM CouponEntity c
    WHERE c.status = :status
    AND c.targetType = :targetType
    ...
    """,
)
fun findAvailableCoupon(...): List<CouponEntity>

// storage/db-core/src/main/kotlin/io/dodn/commerce/storage/db/core/OwnedCouponRepository.kt:12-30
@Query(
    """
    SELECT oc
    FROM OwnedCouponEntity oc
    ...
    """,
)
fun findAvailableCouponBy(...): List<OwnedCouponEntity>

// storage/db-core/src/main/kotlin/io/dodn/commerce/storage/db/core/SettlementTargetRepository.kt:8-22
@Query(
    """
    SELECT NEW io.dodn.commerce.storage.db.core.SettlementTargetDto(...)
    FROM OrderItemEntity oi
    ...
    """,
)
fun findSettlementTargets(...): List<SettlementTargetDto>  // DTO 프로젝션
```

### 영향
- **예측 불가**: 언제 메서드 네이밍을 사용하고, 언제 @Query를 사용할지 기준 없음
- **쿼리 복잡도**: @Query가 너무 많으면 리포지토리가 복잡해짐
- **유지보수**: @Query의 JPQL은 컴파일 타임 체크가 어려움

### 개선 방향
```kotlin
// 명확한 기준 수립

// 1. 단순 쿼리는 메서드 네이밍
fun findByUserIdAndStatus(userId: Long, status: EntityStatus): List<Entity>

// 2. 조건이 3개 이상이거나 복잡한 조인은 @Query
@Query("SELECT e FROM Entity e WHERE ...")
fun findComplexQuery(...): List<Entity>

// 3. DTO 프로젝션은 별도 인터페이스나 클래스
interface EntityProjection {
    val id: Long
    val name: String
}

fun findAllProjectedBy(): List<EntityProjection>

// 4. 복잡한 동적 쿼리는 QueryDSL 또는 Specification 고려
```

---

## 1️⃣1️⃣ 배치 처리의 에러 처리 불일치

### 심각도: 🔴 높음

### 문제점
배치 처리에서 에러를 무시하고 진행하는 패턴이 있어 silent failure 발생 가능합니다.

### 사례

```kotlin
// core/core-api/src/main/kotlin/io/dodn/commerce/core/domain/SettlementService.kt:33-55
fun loadTargets(...): List<SettlementTarget> {
    return try {
        targetRepository.findSettlementTargets(...)
            .chunked(1000)
            .flatMap { chunk ->
                try {
                    // 처리
                } catch (e: Exception) {
                    // 에러 로그만 출력하고 빈 리스트 반환
                    logger.error { "정산 대상 로딩 실패: ${e.message}" }
                    emptyList()  // 에러 무시
                }
            }
    } catch (e: Exception) {
        logger.error { "전체 정산 대상 조회 실패: ${e.message}" }
        emptyList()  // 에러 무시
    }
}

// core/core-api/src/main/kotlin/io/dodn/commerce/core/domain/SettlementService.kt:76-100
fun transfer(...) {
    targets.chunked(1000).forEach { chunk ->
        try {
            // 정산 처리
        } catch (e: Exception) {
            logger.error { "정산 처리 실패: ${e.message}" }
            // 계속 진행 - 에러 무시
        }
    }
}
```

### 영향
- **Silent Failure**: 에러가 발생해도 알림 없이 처리 계속
- **부분 성공 추적 불가**: 어떤 아이템이 실패했는지 알 수 없음
- **데이터 정합성**: 일부만 처리되어 정합성 깨질 수 있음
- **모니터링 어려움**: 에러 발생 여부를 로그로만 확인 가능

### 개선 방향
```kotlin
// 1. 에러 누적 및 보고
data class BatchResult<T>(
    val successes: List<T>,
    val failures: List<BatchFailure>,
)

data class BatchFailure(
    val item: Any,
    val error: Throwable,
)

fun loadTargets(...): BatchResult<SettlementTarget> {
    val successes = mutableListOf<SettlementTarget>()
    val failures = mutableListOf<BatchFailure>()

    targetRepository.findSettlementTargets(...)
        .chunked(1000)
        .forEach { chunk ->
            try {
                successes.addAll(processChunk(chunk))
            } catch (e: Exception) {
                failures.add(BatchFailure(chunk, e))
                logger.error { "Chunk 처리 실패" }
            }
        }

    return BatchResult(successes, failures)
}

// 2. 실패 시 재시도 로직
@Retryable(maxAttempts = 3)
fun processChunk(chunk: List<Item>): List<Result> { ... }

// 3. Dead Letter Queue 패턴
fun transfer(targets: List<SettlementTarget>) {
    targets.forEach { target ->
        try {
            processTarget(target)
        } catch (e: Exception) {
            deadLetterQueue.add(target)  // 실패한 아이템 별도 보관
            logger.error { "정산 실패, DLQ 추가: $target" }
        }
    }
}
```

---

## 1️⃣2️⃣ 검증 로직 분산

### 심각도: 🟡 중간

### 문제점
검증 로직이 여러 계층에 분산되어 있고, Bean Validation이 사용되지 않습니다.

### 사례

#### Request DTO에서 검증
```kotlin
// core/core-api/src/main/kotlin/io/dodn/commerce/core/api/controller/v1/request/AddCartItemRequest.kt:12
fun toAddCartItem() = AddCartItem(
    productId = productId,
    quantity = if (quantity <= 0) throw CoreException(ErrorType.INVALID_REQUEST) else quantity
)
```

#### 도메인 모델 init에서 검증
```kotlin
// core/core-api/src/main/kotlin/io/dodn/commerce/core/domain/PaymentDiscount.kt:16-31
data class PaymentDiscount(...) {
    init {
        if (couponAmount < 0) {
            throw CoreException(ErrorType.INVALID_REQUEST, "쿠폰 할인 금액은 0 이상이어야 합니다")
        }
        if (pointAmount < BigDecimal.ZERO) {
            throw CoreException(ErrorType.INVALID_REQUEST, "포인트 사용 금액은 0 이상이어야 합니다")
        }
    }
}
```

#### 별도 Validator 클래스
```kotlin
// core/core-api/src/main/kotlin/io/dodn/commerce/core/domain/ReviewPolicyValidator.kt
@Component
class ReviewPolicyValidator(...) {
    fun validate(...) { ... }
}
```

#### Bean Validation 미사용
```kotlin
// 현재: 수동 검증
data class AddCartItemRequest(
    val productId: Long,
    val quantity: Int,
)

// 가능한 방법: Bean Validation (사용하지 않음)
data class AddCartItemRequest(
    @field:Positive
    val productId: Long,

    @field:Min(1)
    @field:Max(999)
    val quantity: Int,
)
```

### 영향
- **검증 누락 가능성**: 여러 곳에 분산되어 빠뜨릴 수 있음
- **중복 검증**: 같은 검증이 여러 계층에서 반복
- **일관성 부족**: 에러 메시지와 에러 타입이 일관되지 않음
- **표준 부재**: Bean Validation 미사용으로 자동 검증 불가

### 개선 방향
```kotlin
// 1. Bean Validation 도입
data class AddCartItemRequest(
    @field:Positive(message = "상품 ID는 양수여야 합니다")
    val productId: Long,

    @field:Min(value = 1, message = "수량은 최소 1개 이상이어야 합니다")
    @field:Max(value = 999, message = "수량은 999개를 초과할 수 없습니다")
    val quantity: Int,
) {
    // 변환만 수행, 검증은 Bean Validation에 위임
    fun toAddCartItem() = AddCartItem(productId, quantity)
}

// Controller에서 @Valid 사용
@PostMapping("/v1/cart/items")
fun addCartItem(
    user: User,
    @Valid @RequestBody request: AddCartItemRequest  // @Valid로 자동 검증
): ApiResponse<Unit> {
    cartService.addCartItem(user, request.toAddCartItem())
    return ApiResponse.success(Unit)
}

// 2. 복잡한 비즈니스 검증은 명확한 Validator로 분리
@Component
class PaymentDiscountValidator {
    fun validate(discount: PaymentDiscount) {
        require(discount.couponAmount >= 0) { "쿠폰 할인 금액은 0 이상이어야 합니다" }
        require(discount.pointAmount >= BigDecimal.ZERO) { "포인트 사용 금액은 0 이상이어야 합니다" }
    }
}

// 3. 도메인 모델은 검증이 완료된 데이터만 받음
data class PaymentDiscount(
    val couponAmount: Long,
    val pointAmount: BigDecimal,
) {
    // init 블록에서 검증 제거
}
```

---

## 1️⃣3️⃣ 정적 객체 패턴 혼용

### 심각도: 🟡 중간

### 문제점
일부 유틸리티는 Kotlin `object`로 구현되고, 일부는 `@Component`로 구현되어 일관성이 없습니다.

### 사례

#### Kotlin object 사용
```kotlin
// core/core-api/src/main/kotlin/io/dodn/commerce/core/domain/PointAmount.kt:5-8
object PointAmount {
    val REVIEW: BigDecimal = BigDecimal.valueOf(1000)
    val PAYMENT: BigDecimal = BigDecimal.valueOf(2000)
}

// core/core-api/src/main/kotlin/io/dodn/commerce/core/domain/SettlementCalculator.kt:6-19
object SettlementCalculator {
    fun calculate(item: SettlementTarget, deliveryFee: Long): Long { ... }
}

// 사용: 직접 접근
val amount = PointAmount.REVIEW
val result = SettlementCalculator.calculate(...)
```

#### @Component 사용
```kotlin
@Component
class ReviewPolicyValidator(...) { ... }

@Component
class ProductFinder(...) { ... }

// 사용: 의존성 주입
class ReviewService(
    private val reviewPolicyValidator: ReviewPolicyValidator,
) { ... }
```

### 영향
- **패턴 혼재**: 유틸리티를 언제 object로, 언제 @Component로 만들지 기준 없음
- **테스트 어려움**: object는 mocking이 어려움
- **확장성**: object는 의존성 주입 불가, 나중에 확장 시 리팩토링 필요

### 개선 방향
```kotlin
// 명확한 기준 수립

// 1. 순수 상수는 object 사용
object PointAmount {
    val REVIEW: BigDecimal = BigDecimal.valueOf(1000)
    val PAYMENT: BigDecimal = BigDecimal.valueOf(2000)
}

// 2. 순수 함수(외부 의존성 없음)도 object 가능
object SettlementCalculator {
    fun calculate(item: SettlementTarget, deliveryFee: Long): Long = ...
}

// 3. 외부 의존성이 있으면 @Component
@Component
class ReviewPolicyValidator(
    private val reviewRepository: ReviewRepository,  // 의존성 있음
) { ... }

// 4. 테스트가 중요하면 인터페이스 + @Component
interface SettlementCalculator {
    fun calculate(item: SettlementTarget, deliveryFee: Long): Long
}

@Component
class DefaultSettlementCalculator : SettlementCalculator {
    override fun calculate(...): Long = ...
}

// 테스트에서 쉽게 mocking 가능
```

---

## 📊 우선순위 개선 항목

### 🔴 높음 (즉시 개선 필요)
1. **트랜잭션 관리 표준화** - 데이터 정합성에 직접 영향
2. **예외 처리 일관성** - 에러 추적 및 클라이언트 응답 일관성
3. **도메인 모델 vs 엔티티 분리** - 계층 경계 명확화
4. **배치 처리 에러 핸들링** - Silent failure 방지
5. **혼재된 아키텍처 패턴** - Service/Finder/Manager 정리

### 🟡 중간 (점진적 개선)
1. **DTO 변환 패턴 통일** - 코드 일관성
2. **서비스 어노테이션 통일** - 의미 명확화
3. **리포지토리 메서드 명명 규칙** - 예측 가능성
4. **API 응답 타입 명시** - 타입 안정성
5. **엔티티 설계 일관성** - 동시성 제어 및 생성자 단순화
6. **쿼리 메서드 패턴 정리** - 복잡도 관리
7. **검증 로직 표준화** - Bean Validation 도입
8. **정적 객체 패턴 기준 수립** - 테스트 용이성

---

## 🎯 개선 로드맵 제안

### Phase 1: 기초 안정화 (1-2주)
- [ ] Spring Transactional로 통일
- [ ] CoreException 사용 표준화
- [ ] @Service 어노테이션 통일

### Phase 2: 아키텍처 정리 (2-4주)
- [ ] Service/Finder/Manager 패턴 정리 및 통합
- [ ] 도메인 모델과 엔티티 분리 명확화
- [ ] DTO 변환 패턴 통일

### Phase 3: 품질 향상 (4-6주)
- [ ] Bean Validation 도입
- [ ] 배치 처리 에러 핸들링 개선
- [ ] API 응답 타입 명시
- [ ] 리포지토리 메서드 명명 규칙 정립

### Phase 4: 최적화 (지속적)
- [ ] 엔티티 설계 개선
- [ ] 복잡한 쿼리 리팩토링
- [ ] 테스트 커버리지 향상

---

## 📝 개선 시 주의사항

1. **점진적 개선**: 한 번에 모든 것을 바꾸지 말고, 우선순위에 따라 단계적으로 개선
2. **테스트 커버리지**: 리팩토링 전에 테스트 코드 작성 필수
3. **팀 합의**: 새로운 패턴 도입 시 팀 전체의 합의 필요
4. **문서화**: 결정된 패턴은 가이드라인에 명시
5. **코드 리뷰**: 새 코드는 정립된 패턴을 따르는지 검증

---

## 🔗 관련 문서

- [guidelines.md](.claude/guidelines.md) - 프로젝트 개발 가이드라인
- 개선 후 이 문서는 히스토리로 보관하고, guidelines.md를 정제된 표준으로 업데이트

---

**작성자**: Claude Code
**최종 업데이트**: 2026-02-08
