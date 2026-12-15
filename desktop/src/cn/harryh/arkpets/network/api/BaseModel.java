/** Copyright (c) 2022-2026, Harry Huang
 * At GPL-3.0 License
 */
package cn.harryh.arkpets.network.api;

import com.alibaba.fastjson2.annotation.JSONField;

import java.io.Serializable;


/** The common structure of the answers of the web APIs.
 * @param <T> The type of the data.
 */
@SuppressWarnings("unused")
abstract public class BaseModel<T> implements Serializable {
    /** The result code; 0 means success. */
    @JSONField
    public Integer code;
    /** The result message. */
    @JSONField
    public String msg;
    /** The data. */
    @JSONField
    public T data;
}
